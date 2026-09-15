package net.gamatron.ujr.api.javascript;

import net.gamatron.ujr.core.exception.UltralightJavaException;

/**
 * Exception thrown when a Javascript error occurs and propagates back to Java.
 */
public class JavaScriptException extends UltralightJavaException {
    public JavaScriptException(String message) {
        super(message);
    }
}
