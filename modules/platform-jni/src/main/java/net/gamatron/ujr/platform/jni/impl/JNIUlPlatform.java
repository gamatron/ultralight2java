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
    @Override public net.gamatron.ujr.api.image.UltralightImageSource createImageSource(net.gamatron.ujr.api.bitmap.UltralightBitmap bitmap) {
        validateNativeResource(); return net.gamatron.ujr.platform.jni.image.JNIUlImageSource.create(bitmap);
    }
    @Override public net.gamatron.ujr.api.image.UltralightImageSource createImageSource(long width,long height,long textureId,net.gamatron.ujr.api.math.FloatRect uv,net.gamatron.ujr.api.bitmap.UltralightBitmap bitmap) {
        validateNativeResource(); return net.gamatron.ujr.platform.jni.image.JNIUlImageSource.create(width,height,textureId,uv,bitmap);
    }
    private static void checkImageId(String id) {
        Objects.requireNonNull(id,"id");
        if (id.isEmpty() || id.indexOf(0) >= 0 || id.indexOf('\n') >= 0 || id.indexOf('\r') >= 0) throw new IllegalArgumentException("Invalid IMGSRC identifier");
    }
    @Override public void addImageSource(String id,net.gamatron.ujr.api.image.UltralightImageSource source) {
        validateNativeResource(); checkImageId(id); Objects.requireNonNull(source,"source");
        if (!(source instanceof net.gamatron.ujr.platform.jni.image.JNIUlImageSource)) throw new IllegalArgumentException("Image belongs to another provider");
        var value = (net.gamatron.ujr.platform.jni.image.JNIUlImageSource)source; value.validateNativeResource();
        try { nativeAddImageSource(id,value); } finally { java.lang.ref.Reference.reachabilityFence(source); }
    }
    private native void nativeAddImageSource(String id,net.gamatron.ujr.platform.jni.image.JNIUlImageSource source);
    @Override public void removeImageSource(String id) { validateNativeResource(); checkImageId(id); nativeRemoveImageSource(id); }
    private native void nativeRemoveImageSource(String id);
    @Override public net.gamatron.ujr.api.image.UltralightImageSource getImageSource(String id) { validateNativeResource(); checkImageId(id); return nativeGetImageSource(id); }
    private native net.gamatron.ujr.platform.jni.image.JNIUlImageSource nativeGetImageSource(String id);

    private net.gamatron.ujr.api.font.UltralightFontLoader fontLoaderDelegate;
    @Override public net.gamatron.ujr.api.font.UltralightFontFile createFontFile(net.gamatron.ujr.api.font.UltralightFontSource source) {
        validateNativeResource(); return net.gamatron.ujr.platform.jni.font.JNIUlFontFile.create(source);
    }
    @Override public void setFontLoader(net.gamatron.ujr.api.font.UltralightFontLoader loader) {
        net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy(); validateNativeResource();
        nativeSetFontLoader(loader == null ? null : new net.gamatron.ujr.platform.jni.font.JNIUlFontLoader(loader)); fontLoaderDelegate = loader;
    }
    private native void nativeSetFontLoader(net.gamatron.ujr.platform.jni.font.JNIUlFontLoader loader);
    @Override public net.gamatron.ujr.api.font.UltralightFontLoader fontLoader() { validateNativeResource(); return fontLoaderDelegate; }

    private net.gamatron.ujr.api.thread.UltralightThreadFactory threadFactoryDelegate;
    @Override public void setThreadFactory(net.gamatron.ujr.api.thread.UltralightThreadFactory factory) {
        net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy(); validateNativeResource();
        nativeSetThreadFactory(factory == null ? null : new net.gamatron.ujr.platform.jni.wrapper.thread.JNIUlThreadFactory(factory)); threadFactoryDelegate = factory;
    }
    private native void nativeSetThreadFactory(net.gamatron.ujr.platform.jni.wrapper.thread.JNIUlThreadFactory factory);
    @Override public net.gamatron.ujr.api.thread.UltralightThreadFactory threadFactory() { validateNativeResource(); return threadFactoryDelegate; }

    private net.gamatron.ujr.api.audio.UltralightAudioOutput audioOutputDelegate;
    @Override public void setAudioOutput(net.gamatron.ujr.api.audio.UltralightAudioOutput output) {
        net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy(); validateNativeResource();
        nativeSetAudioOutput(output == null ? null : new net.gamatron.ujr.platform.jni.wrapper.audio.JNIUlAudioOutput(output));
        audioOutputDelegate = output;
    }
    private native void nativeSetAudioOutput(net.gamatron.ujr.platform.jni.wrapper.audio.JNIUlAudioOutput output);
    @Override public net.gamatron.ujr.api.audio.UltralightAudioOutput audioOutput() { validateNativeResource(); return audioOutputDelegate; }

    private net.gamatron.ujr.api.profiler.UltralightProfiler profilerDelegate;
    private String profilerTracePath;
    @Override public void setProfiler(net.gamatron.ujr.api.profiler.UltralightProfiler profiler) {
        net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy(); validateNativeResource();
        nativeSetProfiler(profiler == null ? null : new net.gamatron.ujr.platform.jni.wrapper.profiler.JNIUlProfiler(profiler));
        profilerDelegate = profiler; profilerTracePath = null;
    }
    private native void nativeSetProfiler(net.gamatron.ujr.platform.jni.wrapper.profiler.JNIUlProfiler profiler);
    @Override public net.gamatron.ujr.api.profiler.UltralightProfiler profiler() { validateNativeResource(); return profilerDelegate; }
    @Override public void setPerfettoProfiler(String path) {
        net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy(); validateNativeResource(); Objects.requireNonNull(path, "path");
        if (path.isEmpty() || path.indexOf(0) >= 0) throw new IllegalArgumentException("Invalid Perfetto output path");
        nativeSetPerfettoProfiler(path); profilerDelegate = null; profilerTracePath = path;
    }
    private native void nativeSetPerfettoProfiler(String path);
    @Override public String perfettoProfilerPath() { validateNativeResource(); return profilerTracePath; }

    // BEGIN SDK URL API
    @Override public net.gamatron.ujr.api.url.UltralightURL parse(String url_string) { validateNativeResource(); return net.gamatron.ujr.platform.jni.url.JNIUltralightURL.parse(url_string); }
    @Override public net.gamatron.ujr.api.url.UltralightURL fromFilePath(String file_path) { validateNativeResource(); return net.gamatron.ujr.platform.jni.url.JNIUltralightURL.fromFilePath(file_path); }
    @Override public String encodeComponent(String component) { validateNativeResource(); return net.gamatron.ujr.platform.jni.url.JNIUltralightURL.encodeComponent(component); }
    @Override public String decodeComponent(String encoded) { validateNativeResource(); return net.gamatron.ujr.platform.jni.url.JNIUltralightURL.decodeComponent(encoded); }
    // END SDK URL API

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
    @Override public net.gamatron.ujr.api.dom.DomColor parseColor(String css) {
        validateNativeResource(); if (css != null && css.indexOf('\0') >= 0) throw new IllegalArgumentException("Embedded NUL in CSS color");
        return nativeParseColor(css);
    }
    private native net.gamatron.ujr.api.dom.DomColor nativeParseColor(String css);
    @Override public String colorToHexString(net.gamatron.ujr.api.dom.DomColor color) { validateNativeResource(); return nativeColorToHexString(Objects.requireNonNull(color)); }
    private native String nativeColorToHexString(net.gamatron.ujr.api.dom.DomColor color);

    @Override
    public void setConfig(UlConfig config) {
        validateNativeResource();
        nativeSetConfig(config);
    }

    private native void nativeSetConfig(UlConfig config);

    @Override
    public void usePlatformFontLoader() {
        validateNativeResource();
        net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy();
        nativeUsePlatformFontLoader(); fontLoaderDelegate = null;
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
        net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy();
        if (nativeCollector == 0) return;
        UltralightJava.getActiveInstance().validateThread();
        nativeValidateServiceClose();
        ObjectCollector.dispose(this, nativeCollector);
    }
    private native void nativeValidateServiceClose();

    @Override
    public void invalidateNativeResource() {
        fontLoaderDelegate = null; profilerDelegate = null; profilerTracePath = null; audioOutputDelegate = null; threadFactoryDelegate = null;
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
    @Override public Object retainForNativeCleanup() { return new Object[]{profilerDelegate, audioOutputDelegate, threadFactoryDelegate, fontLoaderDelegate}; }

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
