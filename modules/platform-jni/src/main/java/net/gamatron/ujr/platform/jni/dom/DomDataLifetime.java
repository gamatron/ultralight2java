package net.gamatron.ujr.platform.jni.dom;

import java.util.WeakHashMap;
import net.gamatron.ujr.platform.jni.impl.JNIUlView;

/** Shared by owning and borrowed context/binding aliases. Renderer-thread confined. */
final class DomDataLifetime {
    long stagingEpoch, publishedEpoch;
    final java.util.concurrent.atomic.AtomicInteger owners = new java.util.concurrent.atomic.AtomicInteger();
    private boolean syncing;
    private final WeakHashMap<JNIUlView, Boolean> views = new WeakHashMap<>();
    boolean attach(JNIUlView view) {
        if (views.put(view, Boolean.TRUE) != null) return false;
        publishedEpoch++;
        return true;
    }
    void detach(JNIUlView view) { views.remove(view); }
    boolean enterSync() {
        if (syncing) return false;
        syncing = true; stagingEpoch++; return true;
    }
    void leaveSync() { syncing = false; }
    void requireUnattached() {
        if (owners.get() == 0) views.clear(); // SDK detaches when the final owning handle is destroyed.
        views.keySet().removeIf(JNIUlView::isNativeResourceClosed);
        if (!views.isEmpty()) throw new IllegalStateException("Published DOM data has a single consumer; detach the context from all Views first");
    }
}
