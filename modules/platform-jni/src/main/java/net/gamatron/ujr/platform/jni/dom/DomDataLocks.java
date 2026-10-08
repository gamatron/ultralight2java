package net.gamatron.ujr.platform.jni.dom;

import java.util.function.Supplier;
import net.gamatron.ujr.api.dom.DomDataBinding;

/** Keep a foreign binding argument alive while the SDK checks context membership. */
final class DomDataLocks {
    private DomDataLocks() {}
    static <T> T call(DomDataLifetime context, DomDataBinding binding, Supplier<T> task) {
        var other = binding == null ? context : ((JNIDomDataBinding) binding).contextLifetime();
        var first = context.id < other.id ? context : other;
        var second = first == context ? other : context;
        synchronized (first) { synchronized (second) { return task.get(); } }
    }
}
