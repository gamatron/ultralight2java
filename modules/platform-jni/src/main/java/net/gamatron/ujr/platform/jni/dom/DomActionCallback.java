package net.gamatron.ujr.platform.jni.dom;

import java.util.function.Consumer;
import java.util.concurrent.atomic.AtomicBoolean;
import net.gamatron.ujr.api.dom.*;

final class DomActionCallback implements Consumer<DomDataAction> {
    final Consumer<DomDataAction> delegate;
    private final DomBindingLifetime binding;
    DomActionCallback(Consumer<DomDataAction> delegate, DomBindingLifetime binding) { this.delegate = delegate; this.binding = binding; }
    @Override public void accept(DomDataAction action) { delegate.accept(action); }
    @SuppressWarnings("unused") // JNI
    void dispatch(int slot, DomDataActionSource source, DomDataPayload[] payload, long staging) {
        var active = new AtomicBoolean(true);
        try (var table = JNIDomDataTable.wrap(staging, () -> active.get() && binding.isAlive(), binding.context, true)) {
            delegate.accept(new DomDataAction(slot, source, payload, table));
        } finally { active.set(false); }
    }
}
