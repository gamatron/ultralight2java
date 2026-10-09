package net.gamatron.ujr.platform.jni.impl.javascript.callbacks;

import net.gamatron.ujr.api.javascript.JSContext;
import net.gamatron.ujr.api.javascript.JSObject;
import net.gamatron.ujr.api.javascript.JSValue;
import net.gamatron.ujr.api.javascript.JavaScriptValueException;
import net.gamatron.ujr.api.javascript.callbacks.JSObjectSetPropertyCallback;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContext;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSObject;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSValue;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.core.util.RendererCallbackScope;

public class JNIJSCJSObjectSetPropertyCallback {
    private final JSObjectSetPropertyCallback delegate;

    public JNIJSCJSObjectSetPropertyCallback(JSObjectSetPropertyCallback delegate) {
        this.delegate = delegate;
    }

    @NativeAccess
    public boolean setProperty(JSCJSContext context, JSCJSObject object, String name, JSCJSValue value) throws JavaScriptValueException {
        RendererCallbackScope.enter();
        try {
            return delegate.onSetProperty(new JSContext(context), new JSObject(object), name, new JSValue(value));
        } finally {
            RendererCallbackScope.leave();
        }
    }
}
