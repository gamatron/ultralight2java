package net.gamatron.ujr.platform.jni.impl.javascript.callbacks;

import net.gamatron.ujr.api.javascript.JSObject;
import net.gamatron.ujr.api.javascript.callbacks.JSObjectFinalizeCallback;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSObject;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.core.util.RendererCallbackScope;

public class JNIJSCJSObjectFinalizeCallback {
    private final JSObjectFinalizeCallback delegate;

    public JNIJSCJSObjectFinalizeCallback(JSObjectFinalizeCallback delegate) {
        this.delegate = delegate;
    }

    @NativeAccess
    public void doFinalize(JSCJSObject object) {
        RendererCallbackScope.enter();
        try {
            delegate.onFinalize(new JSObject(object));
        } finally {
            RendererCallbackScope.leave();
        }
    }
}
