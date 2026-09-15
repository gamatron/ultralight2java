package net.gamatron.ujr.core.platform.abstraction;

import net.gamatron.ujr.api.bitmap.UlBitmapFormat;

public interface UlBitmapFactory {
    UlBitmap create();

    UlBitmap create(long width, long height, UlBitmapFormat format);

    UlBitmap create(long width, long height, UlBitmapFormat format, long alignment);

    UlBitmap create(UlBitmap bitmap);
}
