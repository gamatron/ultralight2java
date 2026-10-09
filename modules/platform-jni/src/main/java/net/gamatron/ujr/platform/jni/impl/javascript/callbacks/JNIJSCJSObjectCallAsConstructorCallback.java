package net.gamatron.ujr.platform.jni.impl.javascript.callbacks;

import net.gamatron.ujr.api.javascript.JSContext;
import net.gamatron.ujr.api.javascript.JSObject;
import net.gamatron.ujr.api.javascript.JSValue;
import net.gamatron.ujr.api.javascript.JavaScriptValueException;
import net.gamatron.ujr.api.javascript.callbacks.JSObjectCallAsConstructorCallback;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContext;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSObject;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSValue;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.core.util.RendererCallbackScope;

import java.util.Objects;

public class JNIJSCJSObjectCallAsConstructorCallback {
    private final JSObjectCallAsConstructorCallback delegate;

    public JNIJSCJSObjectCallAsConstructorCallback(JSObjectCallAsConstructorCallback delegate) {
        this.delegate = delegate;
    }

    @NativeAccess
    JSCJSObject callAsConstructor(
            JSCJSContext context,
            JSCJSObject constructor,
            JSCJSValue[] arguments
    ) throws JavaScriptValueException {
        RendererCallbackScope.enter();
        try {
            JSValue[] argumentValues = new JSValue[arguments.length];
            for (int i = 0; i < arguments.length; i++) {
                argumentValues[i] = new JSValue(arguments[i]);
            }

            JSObject result = delegate.onCallAsConstructor(
                    new JSContext(context),
                    new JSObject(constructor),
                    argumentValues
            );

            Objects.requireNonNull(result, "JSObjectCallAsConstructorCallback should never return Java null\n" +
                    "If you want to return JavaScript null, use context.makeNull() instead");

            return result.getObject();
        } finally {
            RendererCallbackScope.leave();
        }
    }
}
