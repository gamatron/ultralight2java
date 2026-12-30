package net.gamatron.ujr.platform.jni.gc;

import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.impl.JNIUlRenderer;
import net.gamatron.ujr.core.UltralightJava;

import java.lang.ref.ReferenceQueue;
import java.util.LinkedHashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * This helper class allows native code to attach garbage collection callbacks to objects.
 */
public class ObjectCollector {
    // PhantomReference objects themselves must stay reachable until collection.
    private static final ThreadLocal<Set<NativeCollectedObjectReference>> LIVE =
            ThreadLocal.withInitial(LinkedHashSet::new);

    // Queue which contains the objects to be collected
    private static final ThreadLocal<ReferenceQueue<Object>> QUEUE = ThreadLocal.withInitial(ReferenceQueue::new);
    private static final ConcurrentHashMap<Long, Thread> OWNERS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Thread, ConcurrentLinkedQueue<Runnable>> JAVA_CLEANUP =
            new ConcurrentHashMap<>();

    public static void enqueueJavaCleanup(Thread owner, Runnable cleanup) {
        JAVA_CLEANUP.computeIfAbsent(owner, ignored -> new ConcurrentLinkedQueue<>()).add(cleanup);
    }

    private static void processJavaCleanup() {
        ConcurrentLinkedQueue<Runnable> queue = JAVA_CLEANUP.get(Thread.currentThread());
        if (queue == null) return;
        Runnable cleanup;
        while ((cleanup = queue.poll()) != null) cleanup.run();
        if (queue.isEmpty()) JAVA_CLEANUP.remove(Thread.currentThread(), queue);
    }

    /** Enters a public JNI boundary on the active owner thread. */
    public static void enterNativeBoundary() {
        UltralightJava.getActiveInstance().validateThread();
        processRound();
    }
    /**
     * Attaches a native garbage collector to an object.
     *
     * @param object    the object to attach the collector to
     * @param collector the native collector to attach
     */
    @NativeAccess
    public static void attachCollector(Object object, long collector) {
        OWNERS.put(collector, Thread.currentThread());
        LIVE.get().add(new NativeCollectedObjectReference(object, collector, QUEUE.get()));
    }

    /**
     * Processes all objects that are ready to be collected.
     */
    public static void processRound() {
        processJavaCleanup();
        // The inner workings of this method may seem a bit weird and complicated at first,
        // but should ensure a high performance. The idea is to collect multiple objects
        // in one native call, which is why we collect all objects in an array first.

        long[] toCollect = null;
        int used = 0;

        NativeCollectedObjectReference reference;
        while ((reference = (NativeCollectedObjectReference) QUEUE.get().poll()) != null) {
            if (!LIVE.get().remove(reference)) continue;
            OWNERS.remove(reference.getCollector());
            reference.clear();
            // Found a reference to collect
            if (toCollect == null) {
                // Create an array in which we insert collectors
                toCollect = new long[8]; // 8 is an arbitrary number, we should check if this is a good value
            } else if (used == toCollect.length - 1) {
                // The array is full, so we need to create a new one with double the size
                long[] newToCollect = new long[toCollect.length * 2];
                System.arraycopy(toCollect, 0, newToCollect, 0, toCollect.length);
                toCollect = newToCollect;
            }

            // Insert element and advance data pointer
            toCollect[used] = reference.getCollector();
            used++;
        }

        if (toCollect != null) {
            // Run native collectors
            nativeCollect(toCollect, false);
        }
    }

    /**
     * Deterministically releases one collector and removes its phantom fallback.
     * Calling this method repeatedly for the same object is harmless.
     */
    public static void dispose(Object object, long collector) {
        if (collector == 0) {
            if (object instanceof NativeResource) {
                ((NativeResource) object).invalidateNativeResource();
            }
            return;
        }
        validateOwner(collector);

        NativeCollectedObjectReference found = null;
        for (NativeCollectedObjectReference reference : LIVE.get()) {
            if (reference.getCollector() == collector) {
                found = reference;
                break;
            }
        }

        if (found == null) {
            if (object instanceof NativeResource) {
                ((NativeResource) object).invalidateNativeResource();
            }
            return;
        }

        LIVE.get().remove(found);
        OWNERS.remove(collector);
        Object retained = object instanceof NativeResource ? ((NativeResource)object).retainForNativeCleanup() : null;
        found.invalidateIfReachable();
        found.clear();
        try { nativeCollect(new long[] { collector, 0 }, false); }
        finally { java.lang.ref.Reference.reachabilityFence(retained); }
    }

    /** Release references held by callback wrappers as well as application-created views. */
    public static void releaseRendererChildren() {
        net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy();
        var refs = new ArrayList<>(LIVE.get());
        Collections.reverse(refs);
        for (var ref : refs) {
            if (ref.getLiveObject() instanceof RendererChildResource child) dispose(child, ref.getCollector());
        }
    }

    /** Releases all live View and Session wrappers before releasing their renderer. */
    public static void disposeRenderer(Object renderer, long rendererCollector) {
        net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy();
        validateOwner(rendererCollector);
        ArrayList<NativeCollectedObjectReference> selected = new ArrayList<>();
        NativeCollectedObjectReference rendererReference = null;
        for (NativeCollectedObjectReference reference : LIVE.get()) {
            Object object = reference.getLiveObject();
            if (reference.getCollector() == rendererCollector) {
                rendererReference = reference;
            } else if (object instanceof RendererChildResource) {
                selected.add(reference);
            }
        }
        if (rendererReference == null) {
            if (renderer instanceof NativeResource) ((NativeResource) renderer).invalidateNativeResource();
            return;
        }

        Collections.reverse(selected);
        selected.add(rendererReference);
        long[] collectors = new long[selected.size() + 1];
        ArrayList<Object> retained = new ArrayList<>();
        for (int i = 0; i < selected.size(); i++) {
            NativeCollectedObjectReference reference = selected.get(i);
            Object object = reference.getLiveObject();
            if (object instanceof NativeResource) retained.add(((NativeResource)object).retainForNativeCleanup());
            collectors[i] = reference.getCollector();
            OWNERS.remove(reference.getCollector());
            LIVE.get().remove(reference);
            reference.invalidateIfReachable();
            reference.clear();
        }
        try { nativeCollect(collectors, false); }
        finally { java.lang.ref.Reference.reachabilityFence(retained); }
    }

    /** Release all handles at environment shutdown, even those still reachable from Java.
     * All objects from this environment are invalid after this call. */
    public static void collectAll() {
        net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy();
        try {
            for (var ref : new ArrayList<>(LIVE.get())) {
                if (ref.getLiveObject() instanceof JNIUlRenderer renderer)
                    renderer.drainGpuViews();
            }
        } finally {
            releaseAll();
        }
    }

    private static void releaseAll() {
        processJavaCleanup();
        ArrayList<NativeCollectedObjectReference> refs = new ArrayList<>(LIVE.get());
        Collections.reverse(refs);
        LIVE.get().clear();
        long[] handles = new long[refs.size() + 1];
        ArrayList<Object> retained = new ArrayList<>();
        for (int i = 0; i < refs.size(); i++) {
            Object object = refs.get(i).getLiveObject();
            if (object instanceof NativeResource) retained.add(((NativeResource)object).retainForNativeCleanup());
            handles[i] = refs.get(i).getCollector();
            OWNERS.remove(refs.get(i).getCollector());
            refs.get(i).invalidateIfReachable();
            refs.get(i).clear();
        }
        try {
            nativeCollect(handles, true);
        } finally {
            java.lang.ref.Reference.reachabilityFence(retained);
            while (QUEUE.get().poll() != null) { /* discard already disposed references */ }
            LIVE.remove();
            QUEUE.remove();
            JAVA_CLEANUP.remove(Thread.currentThread());
        }
    }

    public static void validateOwner(long collector) {
        Thread owner = OWNERS.get(collector);
        if (owner != null && owner != Thread.currentThread()) {
            throw new IllegalStateException("Native resource must be used on its owner thread");
        }
    }

    // This method requires the collectors array to contain at least one element
    // as it is terminated by a 0 value.
    private static native void nativeCollect(long[] collectors, boolean releaseClassData);
}
