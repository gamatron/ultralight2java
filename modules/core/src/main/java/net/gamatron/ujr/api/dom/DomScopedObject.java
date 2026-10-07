package net.gamatron.ujr.api.dom;

/** Internal base for handles whose child references share a callback lifetime. */
public abstract class DomScopedObject extends DomObject {
    protected final java.util.function.BooleanSupplier scope;
    protected DomScopedObject(long handle, java.util.function.LongConsumer destroy, java.util.function.BooleanSupplier scope) {
        super(handle, destroy); this.scope = java.util.Objects.requireNonNull(scope);
    }
    @Override protected final void checkScope() {
        if (!scope.getAsBoolean()) throw new IllegalStateException("Borrowed DOM handle has expired");
    }
}
