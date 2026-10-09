package net.gamatron.ujr.platform.jni.impl.javascript.callbacks;

import net.gamatron.ujr.api.javascript.callbacks.JSObjectCallAsFunctionCallback;
import net.gamatron.ujr.core.platform.abstraction.javascript.*;
import net.gamatron.ujr.core.util.RendererCallbackScope;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;

/** SDK function data adapter. The SDK holds its lifetime independently of Java function wrappers. */
public final class JNIJSCFunctionCallback {
    private final JNIJSCJSObjectCallAsFunctionCallback callback;
    public JNIJSCFunctionCallback(JSObjectCallAsFunctionCallback callback) {
        this.callback = new JNIJSCJSObjectCallAsFunctionCallback(callback);
    }
    @NativeAccess
    public JSCJSValue call(JSCJSContext context, String name, JSCJSObject function,
                          JSCJSObject thisObject, JSCJSValue[] arguments) throws net.gamatron.ujr.api.javascript.JavaScriptValueException {
        RendererCallbackScope.enter();
        try { return callback.callAsFunction(context, name, function, thisObject, arguments); }
        finally { RendererCallbackScope.leave(); }
    }
}
