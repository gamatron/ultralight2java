package net.gamatron.ujr.platform.jni.impl.javascript.callbacks;

import net.gamatron.ujr.api.javascript.*;
import net.gamatron.ujr.api.javascript.callbacks.JSObjectConvertToTypeCallback;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContext;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSObject;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSValue;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.core.util.RendererCallbackScope;

import java.util.Objects;

public class JNIJSCJSObjectConvertToTypeCallback {
    private final JSObjectConvertToTypeCallback delegate;

    public JNIJSCJSObjectConvertToTypeCallback(JSObjectConvertToTypeCallback delegate) {
        this.delegate = delegate;
    }

    @NativeAccess
    public JSCJSValue convertToType(JSCJSContext context, JSCJSObject object, JSType type) throws JavaScriptValueException {
        RendererCallbackScope.enter();
        try {
            JSValue result = delegate.onConvertToType(new JSContext(context), new JSObject(object), type);

            Objects.requireNonNull(result, "JNIJSCJSObjectConvertToTypeCallback should never return Java null\n" +
                    "If you want to return JavaScript null, use context.makeNull() instead");

            return result.getValue();
        } finally {
            RendererCallbackScope.leave();
        }
    }
}
