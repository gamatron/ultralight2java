package net.gamatron.ujr.platform.jni.impl.javascript.callbacks;

import net.gamatron.ujr.api.javascript.JSContext;
import net.gamatron.ujr.api.javascript.JSObject;
import net.gamatron.ujr.api.javascript.callbacks.JSObjectGetPropertyNamesCallback;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContext;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSObject;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.core.util.RendererCallbackScope;

import java.util.Objects;

public class JNIJSCJSObjectGetPropertyNamesCallback {
    private final JSObjectGetPropertyNamesCallback delegate;

    public JNIJSCJSObjectGetPropertyNamesCallback(JSObjectGetPropertyNamesCallback delegate) {
        this.delegate = delegate;
    }

    @NativeAccess
    public String[] getPropertyNames(JSCJSContext context, JSCJSObject object) {
        RendererCallbackScope.enter();
        try {
            String[] result = delegate.onGetPropertyNames(new JSContext(context), new JSObject(object));
            Objects.requireNonNull(result, "The result of the JSObjectGetPropertyNamesCallback must not be null");

            return result;
        } finally {
            RendererCallbackScope.leave();
        }
    }
}
