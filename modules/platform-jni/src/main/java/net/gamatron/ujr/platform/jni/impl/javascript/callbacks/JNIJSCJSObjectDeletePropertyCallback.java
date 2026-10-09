package net.gamatron.ujr.platform.jni.impl.javascript.callbacks;

import net.gamatron.ujr.api.javascript.JSContext;
import net.gamatron.ujr.api.javascript.JSObject;
import net.gamatron.ujr.api.javascript.JavaScriptValueException;
import net.gamatron.ujr.api.javascript.callbacks.JSObjectDeletePropertyCallback;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContext;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSObject;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.core.util.RendererCallbackScope;

public class JNIJSCJSObjectDeletePropertyCallback {
    private final JSObjectDeletePropertyCallback delegate;

    public JNIJSCJSObjectDeletePropertyCallback(JSObjectDeletePropertyCallback delegate) {
        this.delegate = delegate;
    }

    @NativeAccess
    public boolean deleteProperty(JSCJSContext context, JSCJSObject object, String name) throws JavaScriptValueException {
        RendererCallbackScope.enter();
        try {
            return delegate.onDeleteProperty(new JSContext(context), new JSObject(object), name);
        } finally {
            RendererCallbackScope.leave();
        }
    }
}
