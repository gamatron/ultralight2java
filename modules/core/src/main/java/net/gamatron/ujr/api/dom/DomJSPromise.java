package net.gamatron.ujr.api.dom;

/** Two independently owned handles from createPromise(). Close both when finished. */
public record DomJSPromise(DomJSValue value, DomJSPromiseResolver resolver) implements AutoCloseable {
    public DomJSPromise { java.util.Objects.requireNonNull(value); java.util.Objects.requireNonNull(resolver); }
    @Override public void close() { try { value.close(); } finally { resolver.close(); } }
}
