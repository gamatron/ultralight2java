package net.gamatron.ujr.api.dom;

/** A checked DOM failure reported by the native SDK (ULDOMErrorCode). */
public final class DomException extends RuntimeException {
    private final int code;
    public DomException(int code, String message) { super(message); this.code = code; }
    public int code() { return code; }
}
