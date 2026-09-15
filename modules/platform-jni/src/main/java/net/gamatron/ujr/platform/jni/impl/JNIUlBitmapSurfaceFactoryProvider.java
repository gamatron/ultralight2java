package net.gamatron.ujr.platform.jni.impl;

import net.gamatron.ujr.api.surface.UltralightSurfaceFactory;
import net.gamatron.ujr.core.platform.abstraction.UlBitmapSurfaceFactoryProvider;

public class JNIUlBitmapSurfaceFactoryProvider implements UlBitmapSurfaceFactoryProvider {
    @Override
    public UltralightSurfaceFactory getBitmapSurfaceFactory() {
        return nativeGetBitmapSurfaceFactory();
    }

    private native UltralightSurfaceFactory nativeGetBitmapSurfaceFactory();
}
