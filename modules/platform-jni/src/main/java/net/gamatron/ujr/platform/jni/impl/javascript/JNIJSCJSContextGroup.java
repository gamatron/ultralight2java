package net.gamatron.ujr.platform.jni.impl.javascript;

import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContextGroup;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.gc.NativeResource;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;
import net.gamatron.ujr.core.UltralightJava;

import java.util.Objects;

public class JNIJSCJSContextGroup implements JSCJSContextGroup, NativeResource {
    @NativeAccess
    private long handle;
    @NativeAccess private long identity;

    @NativeAccess
    private long collector;

    private JNIJSCJSContextGroup() {
        throw new RuntimeException("Allocate in native code without calling constructor");
    }

    @Override
    public void close() {
        if (collector == 0) return;
        UltralightJava.getActiveInstance().validateThread();
        ObjectCollector.dispose(this, collector);
    }

    @Override
    public void invalidateNativeResource() {
        handle = 0;
        collector = 0;
    }

    @Override
    public boolean isNativeResourceClosed() {
        return collector == 0;
    }

    @Override public long nativeCollectorHandle() { return collector; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof JNIJSCJSContextGroup)) return false;
        JNIJSCJSContextGroup that = (JNIJSCJSContextGroup) o;
        return identity == that.identity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(identity);
    }
}
