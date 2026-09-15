package net.gamatron.ujr.platform.jni.wrapper.surface;

import net.gamatron.ujr.api.math.IntRect;
import net.gamatron.ujr.api.surface.UltralightSurface;
import net.gamatron.ujr.api.util.UltralightBuffer;
import net.gamatron.ujr.platform.jni.ffi.JNIUlNativePixelBuffer;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.ffi.NativePixelBufferHolder;
import net.gamatron.ujr.platform.jni.gc.NativeResource;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;
import net.gamatron.ujr.core.UltralightJava;

import java.util.Objects;
import java.lang.ref.WeakReference;

public class JNIUlSurfaceNative implements UltralightSurface, NativePixelBufferHolder {
    @NativeAccess
    private long handle;

    @NativeAccess
    private Object owner;

    @NativeAccess
    private long lockedPixels;
    private WeakReference<UltralightBuffer> lockedPixelsBuffer;
    private boolean pixelsLocked;

    protected JNIUlSurfaceNative() {
        throw new RuntimeException("Allocate in native code without calling constructor");
    }

    protected final void validateSurface() {
        UltralightJava.getActiveInstance().validateThread();
        if (handle == 0 || owner instanceof NativeResource && ((NativeResource) owner).isNativeResourceClosed()) {
            throw new IllegalStateException("Surface owner is closed");
        }
        ObjectCollector.processRound();
    }

    void closePixelLease() {
        if (!pixelsLocked) return;
        UltralightBuffer lease = lockedPixelsBuffer == null ? null : lockedPixelsBuffer.get();
        if (lease != null) lease.close(); else unlockPixels(null);
    }

    @Override
    public long width() {
        validateSurface();
        return nativeWidth();
    }

    private native long nativeWidth();

    @Override
    public long height() {
        validateSurface();
        return nativeHeight();
    }

    private native long nativeHeight();

    @Override
    public long rowBytes() {
        validateSurface();
        return nativeRowBytes();
    }

    private native long nativeRowBytes();

    @Override
    public long size() {
        validateSurface();
        return nativeSize();
    }

    private native long nativeSize();

    @Override
    public UltralightBuffer lockPixels() {
        validateSurface();
        if (pixelsLocked) throw new IllegalStateException("Pixels are already locked");
        UltralightBuffer lease = new JNIUlNativePixelBuffer(this, nativeLockPixels());
        pixelsLocked = true;
        lockedPixelsBuffer = new WeakReference<>(lease);
        return lease;
    }

    private native /* ByteBuffer or byte[] */ Object nativeLockPixels();

    @Override
    public void unlockPixels(byte[] storage) {
        if (!pixelsLocked) return;
        validateSurface();
        nativeUnlockPixels(storage);
        pixelsLocked = false;
        lockedPixelsBuffer = null;
    }

    public native void nativeUnlockPixels(byte[] storage);

    @Override
    public void resize(long width, long height) {
        validateSurface();
        if (pixelsLocked) throw new IllegalStateException("Cannot resize while pixels are locked");
        nativeResize(width, height);
    }

    private native void nativeResize(long width, long height);

    @Override
    public void setDirtyBounds(IntRect bounds) {
        validateSurface();
        nativeSetDirtyBounds(bounds);
    }

    private native void nativeSetDirtyBounds(IntRect bounds);

    @Override
    public IntRect dirtyBounds() {
        validateSurface();
        return nativeDirtyBounds();
    }

    private native IntRect nativeDirtyBounds();

    @Override
    public void clearDirtyBounds() {
        validateSurface();
        nativeClearDirtyBounds();
    }

    private native void nativeClearDirtyBounds();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof JNIUlSurfaceNative)) return false;
        JNIUlSurfaceNative that = (JNIUlSurfaceNative) o;
        return handle == that.handle && lockedPixels == that.lockedPixels;
    }

    @Override
    public int hashCode() {
        return Objects.hash(handle, lockedPixels);
    }
}
