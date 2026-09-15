package net.gamatron.ujr.platform.jni.impl;

import net.gamatron.ujr.api.clipboard.UltralightClipboard;
import net.gamatron.ujr.api.filesystem.UltralightFilesystem;
import net.gamatron.ujr.api.logger.UltralightLogger;
import net.gamatron.ujr.api.surface.UltralightSurfaceFactory;
import net.gamatron.ujr.core.platform.abstraction.UlPlatform;
import net.gamatron.ujr.api.config.UlConfig;
import net.gamatron.ujr.core.platform.abstraction.UlRenderer;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.gc.NativeResource;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;
import net.gamatron.ujr.core.UltralightJava;
import net.gamatron.ujr.platform.jni.wrapper.filesystem.JNIUlFilesystem;
import net.gamatron.ujr.platform.jni.wrapper.logger.JNIUlLogger;
import net.gamatron.ujr.platform.jni.wrapper.surface.JNIUlSurfaceFactory;
import net.gamatron.ujr.platform.jni.wrapper.clipboard.JNIUlClipboard;

import java.util.Objects;

public class JNIUlPlatform implements UlPlatform, NativeResource {
    @NativeAccess
    private long handle;
    @NativeAccess private long identity;

    @NativeAccess
    private long nativeCollector;
    private UltralightLogger loggerDelegate;
    private UltralightFilesystem filesystemDelegate;
    private UltralightClipboard clipboardDelegate;
    private UltralightSurfaceFactory surfaceFactoryDelegate;

    private JNIUlPlatform() {
        throw new RuntimeException("Allocate in native code without calling constructor");
    }

    @Override
    public void setGPUDriver(net.gamatron.ujr.api.gpu.UltralightGPUDriver driver) { validateNativeResource(); nativeSetGPUDriver(driver); }
    private native void nativeSetGPUDriver(net.gamatron.ujr.api.gpu.UltralightGPUDriver driver);

    @Override
    public String version() { validateNativeResource(); return nativeVersion(); }
    private native String nativeVersion();

    @Override
    public void setConfig(UlConfig config) {
        validateNativeResource();
        nativeSetConfig(config);
    }

    private native void nativeSetConfig(UlConfig config);

    @Override
    public void usePlatformFontLoader() {
        validateNativeResource();
        nativeUsePlatformFontLoader();
    }

    private native void nativeUsePlatformFontLoader();

    @Override
    public void setLogger(UltralightLogger logger) {
        validateNativeResource();
        nativeSetLogger(logger == null ? null : new JNIUlLogger(logger));
        loggerDelegate = logger;
    }

    private native void nativeSetLogger(JNIUlLogger logger);

    @Override
    public UltralightLogger getLogger() {
        validateNativeResource();
        return loggerDelegate;
    }

    private native UltralightLogger nativeGetLogger();

    @Override
    public void setFilesystem(UltralightFilesystem filesystem) {
        validateNativeResource();
        nativeSetFilesystem(filesystem == null ? null : new JNIUlFilesystem(filesystem));
        filesystemDelegate = filesystem;
    }

    private native void nativeSetFilesystem(JNIUlFilesystem filesystem);

    @Override
    public UltralightFilesystem getFilesystem() {
        validateNativeResource();
        return filesystemDelegate;
    }

    private native UltralightFilesystem nativeGetFilesystem();

    @Override
    public void setClipboard(UltralightClipboard clipboard) {
        validateNativeResource();
        nativeSetClipboard(clipboard == null ? null : new JNIUlClipboard(clipboard));
        clipboardDelegate = clipboard;
    }

    private native void nativeSetClipboard(JNIUlClipboard clipboard);

    @Override
    public UltralightClipboard getClipboard() {
        validateNativeResource();
        return clipboardDelegate;
    }

    private native UltralightClipboard nativeGetClipboard();

    @Override
    public void setSurfaceFactory(UltralightSurfaceFactory surfaceFactory) {
        validateNativeResource();
        nativeSetSurfaceFactory(surfaceFactory == null ? null : new JNIUlSurfaceFactory(surfaceFactory));
        surfaceFactoryDelegate = surfaceFactory;
    }

    private native void nativeSetSurfaceFactory(JNIUlSurfaceFactory surfaceFactory);

    @Override
    public UltralightSurfaceFactory surfaceFactory() {
        validateNativeResource();
        return surfaceFactoryDelegate;
    }

    private native UltralightSurfaceFactory nativeSurfaceFactory();

    @Override
    public UlRenderer createRenderer() {
        validateNativeResource();
        return nativeCreateRenderer();
    }

    private native UlRenderer nativeCreateRenderer();

    @Override
    public void close() {
        if (nativeCollector == 0) return;
        UltralightJava.getActiveInstance().validateThread();
        ObjectCollector.dispose(this, nativeCollector);
    }

    @Override
    public void invalidateNativeResource() {
        handle = 0;
        nativeCollector = 0;
        loggerDelegate = null;
        filesystemDelegate = null;
        clipboardDelegate = null;
        surfaceFactoryDelegate = null;
    }

    @Override
    public boolean isNativeResourceClosed() {
        return nativeCollector == 0;
    }

    @Override public long nativeCollectorHandle() { return nativeCollector; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof JNIUlPlatform)) return false;
        JNIUlPlatform that = (JNIUlPlatform) o;
        return identity == that.identity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(identity);
    }
}
