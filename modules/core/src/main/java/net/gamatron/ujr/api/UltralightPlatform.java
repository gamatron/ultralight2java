package net.gamatron.ujr.api;

import net.gamatron.ujr.api.clipboard.UltralightClipboard;
import net.gamatron.ujr.api.filesystem.UltralightFilesystem;
import net.gamatron.ujr.api.logger.UltralightLogger;
import net.gamatron.ujr.api.surface.UltralightSurfaceFactory;
import net.gamatron.ujr.core.platform.abstraction.UlPlatform;
import net.gamatron.ujr.core.platform.abstraction.UlPlatformProvider;
import net.gamatron.ujr.api.config.UlConfig;
import net.gamatron.ujr.core.platform.abstraction.UlRenderer;
import net.gamatron.ujr.core.util.ApiProvider;

public class UltralightPlatform {
    // SDK ImageSource provider: identifiers correspond to IMGSRC-V1 files.
    public net.gamatron.ujr.api.image.UltralightImageSource createImageSource(net.gamatron.ujr.api.bitmap.UltralightBitmap bitmap) { return platform.createImageSource(bitmap); }
    public net.gamatron.ujr.api.image.UltralightImageSource createImageSource(long width,long height,long textureId,net.gamatron.ujr.api.math.FloatRect uv,net.gamatron.ujr.api.bitmap.UltralightBitmap bitmap) { return platform.createImageSource(width,height,textureId,uv,bitmap); }
    public void addImageSource(String id,net.gamatron.ujr.api.image.UltralightImageSource source) { platform.addImageSource(id,source); }
    public void removeImageSource(String id) { platform.removeImageSource(id); }
    public net.gamatron.ujr.api.image.UltralightImageSource getImageSource(String id) { return platform.getImageSource(id); }

    /** Install before renderer creation. SDK owns the resulting native thread handles. */
    public void setThreadFactory(net.gamatron.ujr.api.thread.UltralightThreadFactory factory) { platform.setThreadFactory(factory); }
    public net.gamatron.ujr.api.thread.UltralightThreadFactory threadFactory() { return platform.threadFactory(); }

    /** Install before creating the renderer. Callbacks can run on several native threads. */
    public void setAudioOutput(net.gamatron.ujr.api.audio.UltralightAudioOutput output) { platform.setAudioOutput(output); }
    public net.gamatron.ujr.api.audio.UltralightAudioOutput audioOutput() { return platform.audioOutput(); }

    /** Install before creating the renderer. The platform retains the profiler until shutdown. */
    public void setProfiler(net.gamatron.ujr.api.profiler.UltralightProfiler profiler) { platform.setProfiler(profiler); }
    /** Java callback delegate, or null when none/SDK Perfetto is installed. */
    public net.gamatron.ujr.api.profiler.UltralightProfiler profiler() { return platform.profiler(); }
    /** Install the SDK-owned Perfetto writer before creating the renderer. */
    public void setPerfettoProfiler(String path) { platform.setPerfettoProfiler(path); }
    /** Installed SDK Perfetto path, or null for none/a Java delegate. */
    public String perfettoProfilerPath() { return platform.perfettoProfilerPath(); }

    // BEGIN SDK URL API
    public net.gamatron.ujr.api.url.UltralightURL parse(String url_string) { return platform.parse(url_string); }
    public net.gamatron.ujr.api.url.UltralightURL fromFilePath(String file_path) { return platform.fromFilePath(file_path); }
    public String encodeComponent(String component) { return platform.encodeComponent(component); }
    public String decodeComponent(String encoded) { return platform.decodeComponent(encoded); }
    // END SDK URL API

    public net.gamatron.ujr.api.font.UltralightFontFile createFontFile(net.gamatron.ujr.api.font.UltralightFontSource source) { return platform.createFontFile(source); }
    /** Install before creating the renderer. Null clears the loader. */
    public void setFontLoader(net.gamatron.ujr.api.font.UltralightFontLoader loader) { platform.setFontLoader(loader); }
    public net.gamatron.ujr.api.font.UltralightFontLoader fontLoader() { return platform.fontLoader(); }

    // We need the provider API to get the native platform instance
    private static final ApiProvider<UlPlatformProvider> PROVIDER_API = new ApiProvider<>(UlPlatformProvider.class);

    // Cache the instance per thread, as only one can exist
    private static final ThreadLocal<UltralightPlatform> THREAD_INSTANCE = new ThreadLocal<>();

    // The underlying platform instance
    private final UlPlatform platform;

    /**
     * Retrieves the active Ultralight platform instance for the current thread.
     *
     * @return the active Ultralight platform instance
     */
    public static UltralightPlatform instance() {
        UltralightPlatform instance = THREAD_INSTANCE.get();
        if (instance != null) {
            return instance;
        }

        // If no instance is active, create a new one
        UlPlatform platform = PROVIDER_API.require().instance();
        instance = new UltralightPlatform(platform);

        THREAD_INSTANCE.set(instance);

        return instance;
    }

    /**
     * Creates a new Ultralight platform instance with the underlying platform provided by the
     * {@link UlPlatformProvider} API.
     *
     * @param platform the underlying platform
     */
    private UltralightPlatform(UlPlatform platform) {
        this.platform = platform;
    }

    /** Internal lifecycle hook used when the active environment is closed. */
    public static void clearThreadInstance() {
        THREAD_INSTANCE.remove();
    }

    /**
     * Sets the configuration for the platform.
     *
     * @param config the configuration
     * @throws IllegalArgumentException if the configuration is invalid
     */
    public void setConfig(UlConfig config) {
        platform.setConfig(config);
    }

    /** @return the version reported by the loaded native Ultralight library */
    public String version() { return platform.version(); }
    /** SDK CSS color parsing. Null or invalid CSS returns an invalid color. */
    public net.gamatron.ujr.api.dom.DomColor parseColor(String css) { return platform.parseColor(css); }
    public String colorToHexString(net.gamatron.ujr.api.dom.DomColor color) { return platform.colorToHexString(color); }

    /** Install an OpenGL-oriented GPU driver before creating the renderer. Null disables it. */
    public void setGPUDriver(net.gamatron.ujr.api.gpu.UltralightGPUDriver driver) { platform.setGPUDriver(driver); }

    // TODO: get/set Font loader with Java objects

    /**
     * Sets the font loader to be the platform font loader.
     */
    public void usePlatformFontLoader() {
        platform.usePlatformFontLoader();
    }

    /**
     * Set the Logger (to handle error messages and debug output).
     *
     * @param logger the logger
     */
    public void setLogger(UltralightLogger logger) {
        platform.setLogger(logger);
    }

    /**
     * Get the Logger.
     *
     * @return the current logger, or {@code null}, if none is set
     */
    public UltralightLogger getLogger() {
        return platform.getLogger();
    }


    /**
     * Sets the filesystem to be used by Ultralight.
     *
     * @param filesystem the filesystem
     */
    public void setFilesystem(UltralightFilesystem filesystem) {
        platform.setFilesystem(filesystem);
    }

    /**
     * Retrieves the filesystem used by Ultralight.
     *
     * @return the filesystem, or {@code null}, if none is set
     */
    public UltralightFilesystem getFilesystem() {
        return platform.getFilesystem();
    }

    /**
     * Set the Clipboard (will be used for all clipboard operations)
     *
     * @param clipboard a user-defined Clipboard implementation
     */
    public void setClipboard(UltralightClipboard clipboard) {
        platform.setClipboard(clipboard);
    }

    /**
     * Retrieves the clipboard used by Ultralight.
     *
     * @return the clipboard, or {@code null}, if none is set
     */
    public UltralightClipboard getClipboard() {
        return platform.getClipboard();
    }

    // TODO: fix doc comment references

    /**
     * Set the {@link UltralightSurfaceFactory}.
     * <p>
     * This can be used to provide a platform-specific bitmap surface for View to paint into when
     * the CPU renderer is enabled. See {@link UltralightView#surface()}.
     * <p>
     * A default BitmapSurfaceFactory is defined if you never call this,  {@link UltralightView#surface()} can
     * be safely cast to {@link net.gamatron.ujr.api.bitmap.UltralightBitmapSurface}.
     *
     * @param surfaceFactory the surface factory to use
     */
    public void setSurfaceFactory(UltralightSurfaceFactory surfaceFactory) {
        platform.setSurfaceFactory(surfaceFactory);
    }

    /**
     * Retrieves the surface factory used by Ultralight.
     *
     * @return the surface factory, or {@code null}, if none is set
     */
    public UltralightSurfaceFactory surfaceFactory() {
        return platform.surfaceFactory();
    }

    /* package */ UlRenderer createRenderer() {
        return platform.createRenderer();
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof UltralightPlatform)) {
            return false;
        }

        return platform.equals(((UltralightPlatform) obj).platform);
    }

    @Override
    public int hashCode() {
        return platform.hashCode();
    }
}
