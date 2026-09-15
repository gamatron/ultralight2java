package net.gamatron.ujr.platform.jni.wrapper.buffer;

import net.gamatron.ujr.api.util.UltralightBuffer;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.gc.NativeResource;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;
import net.gamatron.ujr.core.UltralightJava;

import java.nio.ByteBuffer;
import java.util.Objects;

public class JNIUlBufferNative implements UltralightBuffer, NativeResource {
    // Note that this class is allocated by native code without calling the constructor
    private JNIUlBufferNative() {
        throw new RuntimeException("Allocate in native code without calling constructor");
    }

    @NativeAccess
    private long handle;
    @NativeAccess private long identity;
    @NativeAccess
    private long collector;
    private ByteBuffer buffer;

    @Override
    public ByteBuffer asByteBuffer() {
        validateNativeResource();

        if (buffer == null) {
            buffer = nativeAsByteBuffer();
        }

        return buffer;
    }

    private native ByteBuffer nativeAsByteBuffer();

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
        buffer = null;
    }

    @Override
    public boolean isNativeResourceClosed() {
        return collector == 0;
    }

    @Override public long nativeCollectorHandle() { return collector; }

    @Override
    public boolean equals(Object o) {
        // Ignores buffer, only compares handle

        if (this == o) return true;
        if (!(o instanceof JNIUlBufferNative)) return false;
        JNIUlBufferNative that = (JNIUlBufferNative) o;
        return identity == that.identity;
    }

    @Override
    public int hashCode() {
        // Ignores buffer, only hashes handle
        return Objects.hash(identity);
    }
}
