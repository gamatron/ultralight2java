package net.gamatron.ujr.core.exception;

/**
 * Base class for all checked Ultralight Java exceptions.
 * <p>
 * This class is provided as a convenience "catch-alL" solution to catch <b>checked</b> exceptions
 * from this library. Consider using more concrete catch clauses where possible!
 * <p>
 * It's unchecked counterpart is {@link UltralightJavaRuntimeException}.
 */
public class UltralightJavaException extends Exception {
    public UltralightJavaException(String message) {
        super(message);
    }

    public UltralightJavaException(String message, Throwable cause) {
        super(message, cause);
    }

    public UltralightJavaException(Throwable cause) {
        super(cause);
    }
}
