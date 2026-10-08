package net.gamatron.ujr.core.platform.abstraction;

import net.gamatron.ujr.api.bitmap.UlBitmapFormat;

public interface UlBitmapFactory {
    default net.gamatron.ujr.api.bitmap.UlBitmapFormatInfo formatInfo(UlBitmapFormat format) { throw new UnsupportedOperationException("Bitmap metadata unavailable"); }
    default boolean isCompressedFormat(UlBitmapFormat format) { throw new UnsupportedOperationException("Bitmap metadata unavailable"); }
    default long maxDimension() { throw new UnsupportedOperationException("Bitmap metadata unavailable"); }

    UlBitmap create();

    UlBitmap create(long width, long height, UlBitmapFormat format);

    UlBitmap create(long width, long height, UlBitmapFormat format, long alignment);

    UlBitmap create(UlBitmap bitmap);
}
