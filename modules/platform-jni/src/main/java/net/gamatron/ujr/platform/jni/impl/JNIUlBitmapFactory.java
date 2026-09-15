package net.gamatron.ujr.platform.jni.impl;

import net.gamatron.ujr.api.bitmap.UlBitmapFormat;
import net.gamatron.ujr.core.platform.abstraction.UlBitmap;
import net.gamatron.ujr.core.platform.abstraction.UlBitmapFactory;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;

public class JNIUlBitmapFactory implements UlBitmapFactory {
    @Override
    public UlBitmap create() {
        ObjectCollector.enterNativeBoundary();
        return nativeCreate0();
    }

    private native JNIUlBitmap nativeCreate0();

    @Override
    public UlBitmap create(long width, long height, UlBitmapFormat format) {
        ObjectCollector.enterNativeBoundary();
        return nativeCreate1(width, height, format);
    }

    private native JNIUlBitmap nativeCreate1(long width, long height, UlBitmapFormat format);

    @Override
    public UlBitmap create(long width, long height, UlBitmapFormat format, long alignment) {
        ObjectCollector.enterNativeBoundary();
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
}
