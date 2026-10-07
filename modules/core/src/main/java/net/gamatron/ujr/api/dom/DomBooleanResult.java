package net.gamatron.ujr.api.dom;

/** The operation's success status and its separate native boolean output. */
public record DomBooleanResult(boolean success, boolean value) {
    public static DomBooleanResult fromNative(int flags) {
        return new DomBooleanResult((flags & 1) != 0, (flags & 2) != 0);
    }
}
