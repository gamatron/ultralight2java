package net.gamatron.ujr.core.platform.abstraction;

import net.gamatron.ujr.api.clipboard.UltralightClipboard;
import net.gamatron.ujr.api.config.UlConfig;
import net.gamatron.ujr.api.filesystem.UltralightFilesystem;
import net.gamatron.ujr.api.logger.UltralightLogger;
import net.gamatron.ujr.api.surface.UltralightSurfaceFactory;

public interface UlPlatform {
    // SDK ImageSource provider: identifiers correspond to IMGSRC-V1 files.
    default net.gamatron.ujr.api.image.UltralightImageSource createImageSource(net.gamatron.ujr.api.bitmap.UltralightBitmap bitmap) { throw new UnsupportedOperationException("ImageSource unavailable"); }
    default net.gamatron.ujr.api.image.UltralightImageSource createImageSource(long width,long height,long textureId,net.gamatron.ujr.api.math.FloatRect uv,net.gamatron.ujr.api.bitmap.UltralightBitmap bitmap) { throw new UnsupportedOperationException("ImageSource unavailable"); }
    default void addImageSource(String id,net.gamatron.ujr.api.image.UltralightImageSource source) { throw new UnsupportedOperationException("ImageSource unavailable"); }
    default void removeImageSource(String id) { throw new UnsupportedOperationException("ImageSource unavailable"); }
    default net.gamatron.ujr.api.image.UltralightImageSource getImageSource(String id) { throw new UnsupportedOperationException("ImageSource unavailable"); }

    default void setThreadFactory(net.gamatron.ujr.api.thread.UltralightThreadFactory factory) { throw new UnsupportedOperationException("Thread factory unavailable"); }
    default net.gamatron.ujr.api.thread.UltralightThreadFactory threadFactory() { throw new UnsupportedOperationException("Thread factory unavailable"); }

    default void setAudioOutput(net.gamatron.ujr.api.audio.UltralightAudioOutput output) { throw new UnsupportedOperationException("Audio output unavailable"); }
    default net.gamatron.ujr.api.audio.UltralightAudioOutput audioOutput() { throw new UnsupportedOperationException("Audio output unavailable"); }

    default void setProfiler(net.gamatron.ujr.api.profiler.UltralightProfiler profiler) { throw new UnsupportedOperationException("Profiler unavailable"); }
    default net.gamatron.ujr.api.profiler.UltralightProfiler profiler() { throw new UnsupportedOperationException("Profiler unavailable"); }
    default void setPerfettoProfiler(String path) { throw new UnsupportedOperationException("Perfetto profiler unavailable"); }
    default String perfettoProfilerPath() { throw new UnsupportedOperationException("Profiler unavailable"); }

    // BEGIN SDK URL API
    default net.gamatron.ujr.api.url.UltralightURL parse(String url_string) { throw new UnsupportedOperationException("URL API unavailable"); }
    default net.gamatron.ujr.api.url.UltralightURL fromFilePath(String file_path) { throw new UnsupportedOperationException("URL API unavailable"); }
    default String encodeComponent(String component) { throw new UnsupportedOperationException("URL API unavailable"); }
    default String decodeComponent(String encoded) { throw new UnsupportedOperationException("URL API unavailable"); }
    // END SDK URL API

    default String version() { return "unknown"; }
    default net.gamatron.ujr.api.dom.DomColor parseColor(String css) { throw new UnsupportedOperationException("SDK color parsing unsupported"); }
    default String colorToHexString(net.gamatron.ujr.api.dom.DomColor color) { throw new UnsupportedOperationException("SDK color serialization unsupported"); }

    default void setGPUDriver(net.gamatron.ujr.api.gpu.UltralightGPUDriver driver) { throw new UnsupportedOperationException("GPU driver not supported by provider"); }

    void setConfig(UlConfig config);

    default net.gamatron.ujr.api.font.UltralightFontFile createFontFile(net.gamatron.ujr.api.font.UltralightFontSource source) { throw new UnsupportedOperationException("FontFile unavailable"); }
    default void setFontLoader(net.gamatron.ujr.api.font.UltralightFontLoader loader) { throw new UnsupportedOperationException("FontLoader unavailable"); }
    default net.gamatron.ujr.api.font.UltralightFontLoader fontLoader() { throw new UnsupportedOperationException("FontLoader unavailable"); }
    void usePlatformFontLoader();

    void setLogger(UltralightLogger logger);

    UltralightLogger getLogger();

    void setFilesystem(UltralightFilesystem filesystem);

    UltralightFilesystem getFilesystem();

    void setClipboard(UltralightClipboard clipboard);

    UltralightClipboard getClipboard();

    void setSurfaceFactory(UltralightSurfaceFactory surfaceFactory);

    UltralightSurfaceFactory surfaceFactory();

    UlRenderer createRenderer();
}
