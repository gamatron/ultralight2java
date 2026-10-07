package net.gamatron.ujr.api.bitmap;

/**
 * The various Bitmap formats.
 */
public enum UlBitmapFormat {
    /**
     * Alpha channel only, 8-bits per pixel.
     * <p>
     * Encoding: 8-bits per channel, unsigned normalized.
     * <p>
     * Color-space: Linear (no gamma), alpha-coverage only.
     */
    A8_UNORM,

    /**
     * Blue Green Red Alpha channels, 32-bits per pixel.
     * <p>
     * Encoding: 8-bits per channel, unsigned normalized.
     * <p>
     * Color-space: sRGB gamma with premultiplied linear alpha channel.
     */
    BGRA8_UNORM_SRGB,
    RG8_UNORM,
    BC1_UNORM, BC2_UNORM, BC3_UNORM, BC7_UNORM,
    RGBA16F, RGBA16UI, RGBA32F;

    public boolean isCompressed() { return ordinal() >= BC1_UNORM.ordinal() && ordinal() <= BC7_UNORM.ordinal(); }
    public int blockWidth() { return isCompressed() ? 4 : 1; }
    public int blockHeight() { return isCompressed() ? 4 : 1; }
    public int blockBytes() { return isCompressed() ? (this == BC1_UNORM ? 8 : 16) : bytesPerPixel(); }

    /**
     * Retrieves the number of bytes per pixel for this format.
     *
     * @return the number of bytes per pixel
     */
    public int bytesPerPixel() {
        switch (this) {
            case A8_UNORM:
                return 1;
            case BGRA8_UNORM_SRGB:
                return 4;
            case RG8_UNORM: return 2;
            case RGBA16F: case RGBA16UI: return 8;
            case RGBA32F: return 16;
            case BC1_UNORM: case BC2_UNORM: case BC3_UNORM: case BC7_UNORM:
                throw new IllegalStateException("Block-compressed formats have no per-pixel byte size; use blockBytes()");
            default:
                throw new IllegalStateException("Unknown format: " + this);
        }
    }
}
