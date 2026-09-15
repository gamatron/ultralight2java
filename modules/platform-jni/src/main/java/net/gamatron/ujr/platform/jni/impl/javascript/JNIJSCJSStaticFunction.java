package net.gamatron.ujr.platform.jni.impl.javascript;

import net.gamatron.ujr.api.javascript.JSPropertyAttribute;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.impl.javascript.callbacks.JNIJSCJSObjectCallAsFunctionCallback;

public class JNIJSCJSStaticFunction {
    @NativeAccess
    public String name;

    @NativeAccess
    public JNIJSCJSObjectCallAsFunctionCallback callAsFunction;

    @NativeAccess
    public JSPropertyAttribute[] attributes;
}
