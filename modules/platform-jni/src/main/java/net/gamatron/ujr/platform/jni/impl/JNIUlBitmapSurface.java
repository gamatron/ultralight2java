package net.gamatron.ujr.platform.jni.impl;

import net.gamatron.ujr.api.bitmap.UltralightBitmap;
import net.gamatron.ujr.core.platform.abstraction.UlBitmapSurface;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.wrapper.surface.JNIUlSurfaceNative;

@NativeAccess
public class JNIUlBitmapSurface extends JNIUlSurfaceNative implements UlBitmapSurface {
    @Override
    public UltralightBitmap bitmap() {
        validateSurface();
        return new UltralightBitmap(nativeBitmap());
    }

    private native JNIUlBitmap nativeBitmap();
}
