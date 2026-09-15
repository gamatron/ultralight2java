package net.gamatron.ujr.platform.jni.impl;

import net.gamatron.ujr.core.platform.abstraction.UlSession;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.gc.NativeResource;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;
import net.gamatron.ujr.platform.jni.gc.RendererChildResource;
import net.gamatron.ujr.core.UltralightJava;

import java.util.Objects;

public class JNIUlSession implements UlSession, RendererChildResource {
    @NativeAccess
    private long handle;
    @NativeAccess private long identity;

    @NativeAccess
    private long collector;

    private JNIUlSession() {
        throw new RuntimeException("Allocate in native code without calling constructor");
    }

    @Override
    public boolean isPersistent() {
        validateNativeResource();
        return nativeIsPersistent();
    }

    private native boolean nativeIsPersistent();

    @Override
    public String name() {
        validateNativeResource();
        return nativeName();
    }

    private native String nativeName();

    @Override
    public long id() {
        validateNativeResource();
        return nativeId();
    }

    private native long nativeId();

    @Override
    public String diskPath() {
        validateNativeResource();
        return nativeDiskPath();
    }

    private native String nativeDiskPath();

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
        if (!(o instanceof JNIUlSession)) return false;
        JNIUlSession that = (JNIUlSession) o;
        return identity == that.identity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(identity);
    }
}
