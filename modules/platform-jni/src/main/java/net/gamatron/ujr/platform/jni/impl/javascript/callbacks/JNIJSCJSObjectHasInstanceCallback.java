package net.gamatron.ujr.platform.jni.impl.javascript.callbacks;

import net.gamatron.ujr.api.javascript.JSContext;
import net.gamatron.ujr.api.javascript.JSObject;
import net.gamatron.ujr.api.javascript.JSValue;
import net.gamatron.ujr.api.javascript.JavaScriptValueException;
import net.gamatron.ujr.api.javascript.callbacks.JSObjectHasInstanceCallback;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContext;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSObject;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSValue;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.core.util.RendererCallbackScope;

public class JNIJSCJSObjectHasInstanceCallback {
    private final JSObjectHasInstanceCallback delegate;

    public JNIJSCJSObjectHasInstanceCallback(JSObjectHasInstanceCallback delegate) {
        this.delegate = delegate;
    }

    @NativeAccess
    public boolean hasInstance(JSCJSContext context, JSCJSObject constructor, JSCJSValue possibleInstance) throws JavaScriptValueException {
        RendererCallbackScope.enter();
        try {
            return delegate.onHasInstance(
                    new JSContext(context),
                    new JSObject(constructor),
                    new JSValue(possibleInstance)
            );
        } finally {
            RendererCallbackScope.leave();
        }
    }
}
