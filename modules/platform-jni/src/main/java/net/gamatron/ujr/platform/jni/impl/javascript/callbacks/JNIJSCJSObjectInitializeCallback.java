package net.gamatron.ujr.platform.jni.impl.javascript.callbacks;

import net.gamatron.ujr.api.javascript.JSContext;
import net.gamatron.ujr.api.javascript.JSObject;
import net.gamatron.ujr.api.javascript.callbacks.JSObjectInitializeCallback;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContext;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSObject;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.core.util.RendererCallbackScope;

public class JNIJSCJSObjectInitializeCallback {
    private final JSObjectInitializeCallback delegate;

    public JNIJSCJSObjectInitializeCallback(JSObjectInitializeCallback delegate) {
        this.delegate = delegate;
    }

    @NativeAccess
    public void initialize(JSCJSContext context, JSCJSObject object) {
        RendererCallbackScope.enter();
        try {
            delegate.onInitialize(new JSContext(context), new JSObject(object));
        } finally {
            RendererCallbackScope.leave();
        }
    }
}
