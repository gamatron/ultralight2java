package net.gamatron.ujr.platform.jni.impl.javascript.callbacks;

import net.gamatron.ujr.api.javascript.JSContext;
import net.gamatron.ujr.api.javascript.JSObject;
import net.gamatron.ujr.api.javascript.callbacks.JSObjectHasPropertyCallback;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContext;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSObject;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;

public class JNIJSCJSObjectHasPropertyCallback {
    private final JSObjectHasPropertyCallback delegate;

    public JNIJSCJSObjectHasPropertyCallback(JSObjectHasPropertyCallback delegate) {
        this.delegate = delegate;
    }

    @NativeAccess
    public boolean hasProperty(JSCJSContext context, JSCJSObject object, String name) {
        return delegate.onHasProperty(new JSContext(context), new JSObject(object), name);
    }
}
