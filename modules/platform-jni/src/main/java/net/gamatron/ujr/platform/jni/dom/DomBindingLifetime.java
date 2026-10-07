package net.gamatron.ujr.platform.jni.dom;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

/** Callback state must not retain the binding through the SDK-owned callback global reference. */
final class DomBindingLifetime {
    final DomDataLifetime context;
    private final ArrayList<WeakReference<JNIDomDataBinding>> aliases = new ArrayList<>();
    DomBindingLifetime(DomDataLifetime context) { this.context = context; }
    void add(JNIDomDataBinding binding) { aliases.add(new WeakReference<>(binding)); }
    boolean isAlive() {
        aliases.removeIf(ref -> ref.get() == null);
        for (var ref : aliases) {
            var binding = ref.get();
            if (binding != null && !binding.isClosed() && binding.isAlive()) return true;
        }
        return false;
    }
}
