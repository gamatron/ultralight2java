package net.gamatron.ujr.core.platform.abstraction;

import net.gamatron.ujr.api.bitmap.UltralightBitmap;
import net.gamatron.ujr.api.surface.UltralightSurface;

public interface UlBitmapSurface extends UltralightSurface {
    UltralightBitmap bitmap();
}
