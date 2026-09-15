package net.gamatron.ujr.platform.jni.wrapper.surface;

import net.gamatron.ujr.api.surface.UltralightSurface;
import net.gamatron.ujr.api.surface.UltralightSurfaceFactory;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import java.lang.ref.WeakReference;

public class JNIUlSurfaceFactory {
    private final WeakReference<UltralightSurfaceFactory> delegate;

    public JNIUlSurfaceFactory(UltralightSurfaceFactory delegate) {
        this.delegate = new WeakReference<>(delegate);
    }

    private UltralightSurfaceFactory delegate() {
        UltralightSurfaceFactory value = delegate.get();
        if (value == null) throw new IllegalStateException("Surface factory has been detached");
        return value;
    }

    @NativeAccess
    public JNIUlSurface createSurface(long width, long height) {
        return new JNIUlSurface(delegate().createSurface(width, height));
    }

    @NativeAccess
    public void destroySurface(JNIUlSurface surface) {
        delegate().destroySurface(surface.getDelegate());
    }
}
