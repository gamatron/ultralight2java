package net.gamatron.ujr.api.dom;

/** Owning wrapper value and whether the SDK consumed the supplied holder.
 * If holderTaken is false, the holder stays yours; close it yourself if unused.
 */
public record DomJSClassObject(DomJSValue value, boolean holderTaken) implements AutoCloseable {
    @Override public void close() { if (value != null) value.close(); }
}
