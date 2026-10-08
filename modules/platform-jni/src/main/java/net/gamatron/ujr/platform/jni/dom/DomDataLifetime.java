package net.gamatron.ujr.platform.jni.dom;

import java.util.WeakHashMap;
import net.gamatron.ujr.platform.jni.impl.JNIUlView;

/** Shared by context/binding aliases; data calls hold this object's monitor. */
final class DomDataLifetime {
    private static final java.util.concurrent.atomic.AtomicLong NEXT_ID = new java.util.concurrent.atomic.AtomicLong();
    final long id = NEXT_ID.incrementAndGet();
    final boolean threadSafe;
    DomDataLifetime() { this(false); }
    DomDataLifetime(boolean threadSafe) { this.threadSafe = threadSafe; }
    long stagingEpoch, publishedEpoch;
    final java.util.concurrent.atomic.AtomicInteger owners = new java.util.concurrent.atomic.AtomicInteger();
    private boolean syncing;
    private final WeakHashMap<JNIUlView, DomViewAttachment> views = new WeakHashMap<>();
    private final java.util.HashSet<DomViewAttachment> attachments = new java.util.HashSet<>();
    boolean attach(JNIUlView view) {
        if (views.containsKey(view)) return false;
        var attachment = new DomViewAttachment(); views.put(view, attachment); attachments.add(attachment);
        publishedEpoch++;
        return true;
    }
    Object attachment(JNIUlView view) { return views.get(view); }
    void detach(JNIUlView view) {
        var attachment = views.remove(view);
        if (attachment != null) { attachment.attached = false; attachments.remove(attachment); }
    }
    boolean enterSync() {
        if (syncing) return false;
        syncing = true; stagingEpoch++; return true;
    }
    void leaveSync() { syncing = false; }
    void requireUnattached() {
        if (owners.get() == 0) { views.clear(); attachments.clear(); } // SDK has completed the final owning close.
        attachments.removeIf(attachment -> !attachment.attached);
        if (!attachments.isEmpty()) throw new IllegalStateException("Published DOM data has a single consumer; detach the context from all Views first");
    }
}
