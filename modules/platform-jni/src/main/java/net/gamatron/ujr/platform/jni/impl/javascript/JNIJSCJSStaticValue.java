package net.gamatron.ujr.platform.jni.impl.javascript;

import net.gamatron.ujr.api.javascript.JSPropertyAttribute;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.impl.javascript.callbacks.JNIJSCJSObjectGetPropertyCallback;
import net.gamatron.ujr.platform.jni.impl.javascript.callbacks.JNIJSCJSObjectSetPropertyCallback;

public class JNIJSCJSStaticValue {
    @NativeAccess
    public String name;

    @NativeAccess
    public JNIJSCJSObjectGetPropertyCallback getProperty;

    @NativeAccess
    public JNIJSCJSObjectSetPropertyCallback setProperty;

    @NativeAccess
    public JSPropertyAttribute[] attributes;
}
