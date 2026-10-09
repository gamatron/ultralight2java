package net.gamatron.ujr.platform.jni.impl.javascript.callbacks;

import net.gamatron.ujr.api.javascript.JSContext;
import net.gamatron.ujr.api.javascript.JSValue;
import net.gamatron.ujr.api.javascript.JavaScriptValueException;
import net.gamatron.ujr.api.javascript.callbacks.JSObjectGetPropertyCallback;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContext;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSValue;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.core.util.RendererCallbackScope;

import java.util.Objects;

public class JNIJSCJSObjectGetPropertyCallback {
    private final JSObjectGetPropertyCallback delegate;

    public JNIJSCJSObjectGetPropertyCallback(JSObjectGetPropertyCallback delegate) {
        this.delegate = delegate;
    }

    @NativeAccess
    public JSCJSValue getProperty(JSCJSContext context, JSCJSValue object, String propertyName) throws JavaScriptValueException {
        RendererCallbackScope.enter();
        try {
            JSValue result = delegate.onGetProperty(new JSContext(context), new JSValue(object), propertyName);
            Objects.requireNonNull(result, "JSObjectGetPropertyCallback should never return Java null\n" +
                    "If you want to return JavaScript null, use context.makeNull() instead");

            return result.getValue();
        } finally {
            RendererCallbackScope.leave();
        }
    }
}
