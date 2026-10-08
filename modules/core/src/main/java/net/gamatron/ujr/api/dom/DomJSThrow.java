package net.gamatron.ujr.api.dom;

/** Throw a script value from a Java callback. The bridge consumes and closes this handle. */
public final class DomJSThrow extends RuntimeException {
    private final DomJSValue value;
    public DomJSThrow(DomJSValue value) { super("Java callback threw a script value"); this.value = java.util.Objects.requireNonNull(value); }
    public DomJSValue value() { return value; }
}
