package net.gamatron.ujr.platform.jni.exception;

import net.gamatron.ujr.core.exception.UltralightJavaRebornRuntimeException;

/**
 * An uncaught exception thrown by the native code which could not be associated with a specific
 * java exception.
 */
public class CPPException extends UltralightJavaRebornRuntimeException {
    public CPPException(String message) {
        super(message);
    }
}
