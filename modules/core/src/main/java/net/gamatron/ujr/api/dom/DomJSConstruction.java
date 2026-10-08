package net.gamatron.ujr.api.dom;

/** Native instance identity and optional ownership token returned by a constructor.
 * The nonzero identity is opaque to Java/JNI. The SDK consumes a non-null holder
 * and closes it instead of invoking the class destructor, including failed or
 * duplicate construction. Do not close a transferred holder yourself.
 */
public record DomJSConstruction(long instance, AutoCloseable holder) {
    public DomJSConstruction { if (instance == 0) throw new IllegalArgumentException("Null native instance"); }
    public DomJSConstruction(long instance) { this(instance, null); }
}
