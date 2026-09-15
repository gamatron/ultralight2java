package net.gamatron.ujr.platform.jni.exception;

import net.gamatron.ujr.api.javascript.JSValue;
import net.gamatron.ujr.api.javascript.JavaScriptValueException;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSValue;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;

public class JniJavaScriptValueException extends JavaScriptValueException {
    @NativeAccess
    public JniJavaScriptValueException(JSCJSValue value) {
        super(new JSValue(value), value.toString());
    }
}
