package net.gamatron.ujr.core.platform.abstraction;

import net.gamatron.ujr.api.bitmap.UlBitmapFormat;
import net.gamatron.ujr.api.math.IntRect;
import net.gamatron.ujr.api.util.UltralightBuffer;

import java.nio.ByteBuffer;

public interface UlBitmap extends AutoCloseable {
    default boolean isCompressed() { throw new UnsupportedOperationException("Bitmap compression query unavailable"); }
    default UltralightBuffer encodePNG(boolean convertToRGBA,boolean convertToStraightAlpha) { throw new UnsupportedOperationException("PNG encoding unavailable"); }

    long width();

    @Override
    void close();

    long height();

    IntRect bounds();

    UlBitmapFormat format();

    long bpp();

    long rowBytes();

    long size();

    boolean ownsPixels();

    UltralightBuffer lockPixels();

    ByteBuffer rawPixels();

    boolean isEmpty();

    void erase();

    void set(UlBitmap bitmap);

    boolean drawBitmap(IntRect srcRect, IntRect destRect, UlBitmap bitmap, boolean padRepeat);

    boolean writePNG(String path, boolean convertToRGBA, boolean convertToStraightAlpha);

    boolean resample(UlBitmap bitmap, boolean highQuality);

    void swapRedBlueChannels();

    void convertToStraightAlpha();

    void convertToPremultipliedAlpha();
}
