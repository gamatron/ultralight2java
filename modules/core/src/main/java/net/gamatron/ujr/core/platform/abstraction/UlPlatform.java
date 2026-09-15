package net.gamatron.ujr.core.platform.abstraction;

import net.gamatron.ujr.api.clipboard.UltralightClipboard;
import net.gamatron.ujr.api.config.UlConfig;
import net.gamatron.ujr.api.filesystem.UltralightFilesystem;
import net.gamatron.ujr.api.logger.UltralightLogger;
import net.gamatron.ujr.api.surface.UltralightSurfaceFactory;

public interface UlPlatform {
    default String version() { return "unknown"; }

    default void setGPUDriver(net.gamatron.ujr.api.gpu.UltralightGPUDriver driver) { throw new UnsupportedOperationException("GPU driver not supported by provider"); }

    void setConfig(UlConfig config);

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
