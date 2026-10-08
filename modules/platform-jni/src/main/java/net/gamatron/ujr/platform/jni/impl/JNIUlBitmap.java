package net.gamatron.ujr.platform.jni.impl;

import net.gamatron.ujr.api.bitmap.UlBitmapFormat;
import net.gamatron.ujr.api.math.IntRect;
import net.gamatron.ujr.api.util.UltralightBuffer;
import net.gamatron.ujr.core.platform.abstraction.UlBitmap;
import net.gamatron.ujr.platform.jni.ffi.JNIUlNativePixelBuffer;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.ffi.NativePixelBufferHolder;
import net.gamatron.ujr.platform.jni.gc.NativeResource;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;
import net.gamatron.ujr.core.UltralightJava;

import java.nio.ByteBuffer;
import java.lang.ref.WeakReference;
import java.util.Objects;

public class JNIUlBitmap implements UlBitmap, NativePixelBufferHolder, NativeResource {
    @Override public boolean isCompressed() { validateNativeResource(); return nativeIsCompressed(); }
    private native boolean nativeIsCompressed();
    @Override public UltralightBuffer encodePNG(boolean convertToRGBA,boolean convertToStraightAlpha) { validateNativeResource(); return nativeEncodePNG(convertToRGBA,convertToStraightAlpha); }
    private native UltralightBuffer nativeEncodePNG(boolean convertToRGBA,boolean convertToStraightAlpha);

    @NativeAccess
    private long handle;
    @NativeAccess private long identity;

    @NativeAccess
    private long collector;

    @NativeAccess
    private long lockedPixels;

    private WeakReference<UltralightBuffer> lockedPixelsBuffer;
    private boolean pixelsLocked;

    private JNIUlBitmap() {
        throw new RuntimeException("Allocate in native code without calling constructor");
    }

    @Override
    public long width() {
        validateNativeResource();
        return nativeWidth();
    }

    private native long nativeWidth();

    @Override
    public long height() {
        validateNativeResource();
        return nativeHeight();
    }

    private native long nativeHeight();

    @Override
    public IntRect bounds() {
        validateNativeResource();
        return nativeBounds();
    }

    private native IntRect nativeBounds();

    @Override
    public UlBitmapFormat format() {
        validateNativeResource();
        return nativeFormat();
    }

    private native UlBitmapFormat nativeFormat();

    @Override
    public long bpp() {
        validateNativeResource();
        return nativeBpp();
    }

    private native long nativeBpp();

    @Override
    public long rowBytes() {
        validateNativeResource();
        return nativeRowBytes();
    }

    private native long nativeRowBytes();

    @Override
    public long size() {
        validateNativeResource();
        return nativeSize();
    }

    private native long nativeSize();

    @Override
    public boolean ownsPixels() {
        validateNativeResource();
        return nativeOwnsPixels();
    }

    private native boolean nativeOwnsPixels();

    @Override
    public UltralightBuffer lockPixels() {
        validateNativeResource();
        if (pixelsLocked) throw new IllegalStateException("Pixels are already locked");
        UltralightBuffer lease = new JNIUlNativePixelBuffer(this, nativeLockPixels());
        pixelsLocked = true;
        lockedPixelsBuffer = new WeakReference<>(lease);
        return lease;
    }

    private native Object nativeLockPixels();

    @Override
    public void unlockPixels(byte[] storage) {
        if (!pixelsLocked) return;
        validateNativeResource();
        nativeUnlockPixels(storage);
        pixelsLocked = false;
        lockedPixelsBuffer = null;
    }

    private native void nativeUnlockPixels(byte[] storage);

    @Override
    public ByteBuffer rawPixels() {
        validateNativeResource();
        UltralightBuffer lease = lockedPixelsBuffer == null ? null : lockedPixelsBuffer.get();
        if (!pixelsLocked || lease == null) {
            throw new IllegalStateException("Pixels are not locked");
        }

        return lease.asByteBuffer();
    }

    @Override
    public boolean isEmpty() {
        validateNativeResource();
        return nativeIsEmpty();
    }

    private native boolean nativeIsEmpty();

    @Override
    public void erase() {
        validateNativeResource();
        nativeErase();
    }

    private native void nativeErase();

    @Override
    public void set(UlBitmap bitmap) {
        validateNativeResource();
        if (bitmap instanceof NativeResource) ((NativeResource) bitmap).validateNativeResource();
        nativeSet(bitmap);
    }

    private native void nativeSet(UlBitmap bitmap);

    @Override
    public boolean drawBitmap(IntRect srcRect, IntRect destRect, UlBitmap bitmap, boolean padRepeat) {
        validateNativeResource();
        if (bitmap instanceof NativeResource) ((NativeResource) bitmap).validateNativeResource();
        return nativeDrawBitmap(srcRect, destRect, bitmap, padRepeat);
    }

    private native boolean nativeDrawBitmap(IntRect srcRect, IntRect destRect, UlBitmap bitmap, boolean padRepeat);

    @Override
    public boolean writePNG(String path, boolean convertToRGBA, boolean convertToStraightAlpha) {
        validateNativeResource();
        return nativeWritePNG(path, convertToRGBA, convertToStraightAlpha);
    }

    private native boolean nativeWritePNG(String path, boolean convertToRGBA, boolean convertToStraightAlpha);

    @Override
    public boolean resample(UlBitmap bitmap, boolean highQuality) {
        validateNativeResource();
        if (bitmap instanceof NativeResource) ((NativeResource) bitmap).validateNativeResource();
        return nativeResample(bitmap, highQuality);
    }

    private native boolean nativeResample(UlBitmap bitmap, boolean highQuality);

    @Override
    public void swapRedBlueChannels() {
        validateNativeResource();
        nativeSwapRedBlueChannels();
    }

    private native void nativeSwapRedBlueChannels();

    @Override
    public void convertToStraightAlpha() {
        validateNativeResource();
        nativeConvertToStraightAlpha();
    }

    private native void nativeConvertToStraightAlpha();

    @Override
    public void convertToPremultipliedAlpha() {
        validateNativeResource();
        nativeConvertToPremultipliedAlpha();
    }

    private native void nativeConvertToPremultipliedAlpha();

    @Override
    public void close() {
        if (collector == 0) return;
        UltralightJava.getActiveInstance().validateThread();
        if (pixelsLocked) {
            UltralightBuffer lease = lockedPixelsBuffer == null ? null : lockedPixelsBuffer.get();
            if (lease != null) lease.close(); else unlockPixels(null);
        }
        ObjectCollector.dispose(this, collector);
    }

    @Override
    public void invalidateNativeResource() {
        handle = 0;
        collector = 0;
        lockedPixels = 0;
        lockedPixelsBuffer = null;
        pixelsLocked = false;
    }

    @Override
    public boolean isNativeResourceClosed() {
        return collector == 0;
    }

    @Override public long nativeCollectorHandle() { return collector; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof JNIUlBitmap)) return false;
        JNIUlBitmap that = (JNIUlBitmap) o;
        return identity == that.identity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(identity);
    }
}
