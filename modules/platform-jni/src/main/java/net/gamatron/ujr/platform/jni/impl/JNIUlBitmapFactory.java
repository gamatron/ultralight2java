package net.gamatron.ujr.platform.jni.impl;

import net.gamatron.ujr.api.bitmap.UlBitmapFormat;
import net.gamatron.ujr.core.platform.abstraction.UlBitmap;
import net.gamatron.ujr.core.platform.abstraction.UlBitmapFactory;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;

public class JNIUlBitmapFactory implements UlBitmapFactory {
    @Override public net.gamatron.ujr.api.bitmap.UlBitmapFormatInfo formatInfo(UlBitmapFormat format) { ObjectCollector.enterNativeBoundary(); return nativeFormatInfo(java.util.Objects.requireNonNull(format,"format")); }
    private native net.gamatron.ujr.api.bitmap.UlBitmapFormatInfo nativeFormatInfo(UlBitmapFormat format);
    @Override public boolean isCompressedFormat(UlBitmapFormat format) { ObjectCollector.enterNativeBoundary(); return nativeIsCompressedFormat(java.util.Objects.requireNonNull(format,"format")); }
    private native boolean nativeIsCompressedFormat(UlBitmapFormat format);
    @Override public long maxDimension() { ObjectCollector.enterNativeBoundary(); return nativeMaxDimension(); }
    private native long nativeMaxDimension();

    @Override
    public UlBitmap create() {
        ObjectCollector.enterNativeBoundary();
        return nativeCreate0();
    }

    private native JNIUlBitmap nativeCreate0();

    @Override
    public UlBitmap create(long width, long height, UlBitmapFormat format) {
        ObjectCollector.enterNativeBoundary();
        validateDimensions(width,height); java.util.Objects.requireNonNull(format,"format");
        return nativeCreate1(width, height, format);
    }

    private native JNIUlBitmap nativeCreate1(long width, long height, UlBitmapFormat format);

    @Override
    public UlBitmap create(long width, long height, UlBitmapFormat format, long alignment) {
        ObjectCollector.enterNativeBoundary();
        validateDimensions(width,height); java.util.Objects.requireNonNull(format,"format");
        if (alignment < 0 || alignment > 0xffffffffL) throw new IllegalArgumentException("Bitmap alignment must fit uint32");
        return nativeCreate2(width, height, format, alignment);
    }

    private native JNIUlBitmap nativeCreate2(long width, long height, UlBitmapFormat format, long alignment);

    @Override
    public UlBitmap create(UlBitmap bitmap) {
        ObjectCollector.enterNativeBoundary();
        ((JNIUlBitmap) bitmap).validateNativeResource();
        return nativeCreate3((JNIUlBitmap) bitmap);
    }

    private native JNIUlBitmap nativeCreate3(JNIUlBitmap bitmap);
    private void validateDimensions(long width,long height) {
        long maximum=nativeMaxDimension();
        if(width<0 || height<0 || width>maximum || height>maximum) throw new IllegalArgumentException("Bitmap dimensions exceed SDK bounds: 0.."+maximum);
    }
}
