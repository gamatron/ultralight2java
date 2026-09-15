package net.gamatron.ujr.platform.jni.impl.javascript;

import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSGlobalContext;
import net.gamatron.ujr.platform.jni.gc.NativeResource;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;
import net.gamatron.ujr.core.UltralightJava;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;

@NativeAccess
public class JNIJSCJSGlobalContext extends JNIJSCJSContext implements JSCJSGlobalContext, NativeResource {

    @NativeAccess
    private long collector;
    private JNIJSCJSGlobalContext() {
        super();
        throw new RuntimeException("Allocate in native code without calling constructor");
    }

    @Override
    public void setName(String name) {
        validateNativeResource();
        nativeSetName(name);
    }

    private native void nativeSetName(String name);

    @Override
    public String getName() {
        validateNativeResource();
        return nativeGetName();
    }

    private native String nativeGetName();

    @Override
    public void close() {
        if (collector == 0) return;
        UltralightJava.getActiveInstance().validateThread();
        ObjectCollector.dispose(this, collector);
    }

    @Override
    public void invalidateNativeResource() {
        collector = 0;
        invalidateContext();
    }

    @Override
    public boolean isNativeResourceClosed() {
        return collector == 0;
    }

    @Override public long nativeCollectorHandle() { return collector; }
}
