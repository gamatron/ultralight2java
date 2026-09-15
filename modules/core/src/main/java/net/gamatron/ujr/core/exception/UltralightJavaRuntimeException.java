package net.gamatron.ujr.core.exception;

/**
 * Base class for all unchecked Ultralight Java exceptions.
 * <p>
 * This class is provided as a convenience "catch-alL" solution to catch <b>unchecked</b> exceptions
 * from this library. Consider using more concrete catch clauses where possible!
 * <p>
 * It's checked counterpart is {@link UltralightJavaException}.
 */
public class UltralightJavaRuntimeException extends RuntimeException {
    public UltralightJavaRuntimeException(String message) {
        super(message);
    }

    public UltralightJavaRuntimeException(String message, Throwable cause) {
        super(message, cause);
    }

    public UltralightJavaRuntimeException(Throwable cause) {
        super(cause);
    }
}
