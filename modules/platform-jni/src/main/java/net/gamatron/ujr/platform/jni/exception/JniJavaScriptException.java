package net.gamatron.ujr.platform.jni.exception;

import net.gamatron.ujr.api.javascript.JavaScriptException;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;

public class JniJavaScriptException extends JavaScriptException {
    @NativeAccess
    public JniJavaScriptException(String message) {
        super(message);
    }
}
