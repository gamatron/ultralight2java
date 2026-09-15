package net.gamatron.ujr.platform.jni.impl;

import net.gamatron.ujr.api.surface.UltralightSurfaceFactory;
import net.gamatron.ujr.core.platform.abstraction.UlBitmapSurfaceFactoryProvider;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;

public class JNIUlBitmapSurfaceFactoryProvider implements UlBitmapSurfaceFactoryProvider {
    @Override
    public UltralightSurfaceFactory getBitmapSurfaceFactory() {
        ObjectCollector.enterNativeBoundary();
        return nativeGetBitmapSurfaceFactory();
    }

    private native UltralightSurfaceFactory nativeGetBitmapSurfaceFactory();
}
