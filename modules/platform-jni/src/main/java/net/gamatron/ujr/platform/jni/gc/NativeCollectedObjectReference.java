package net.gamatron.ujr.platform.jni.gc;

import java.lang.ref.PhantomReference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;

/**
 * Phantom reference to a Java object which has a native collector attached.
 */
public class NativeCollectedObjectReference extends PhantomReference<Object> {
    private final long collector;
    private final WeakReference<Object> liveObject;

    public NativeCollectedObjectReference(Object referent, long collector, ReferenceQueue<? super Object> q) {
        super(referent, q);

        this.collector = collector;
        this.liveObject = new WeakReference<>(referent);
    }

    /**
     * Retrieves the native collector that is attached to the object.
     *
     * @return the native collector attached to the object
     */
    public long getCollector() {
        return collector;
    }

    /** Invalidates a still-reachable wrapper during deterministic environment shutdown. */
    public void invalidateIfReachable() {
        Object object = liveObject.get();
        if (object instanceof NativeResource) {
            ((NativeResource) object).invalidateNativeResource();
        }
        liveObject.clear();
    }

    public Object getLiveObject() {
        return liveObject.get();
    }
}
