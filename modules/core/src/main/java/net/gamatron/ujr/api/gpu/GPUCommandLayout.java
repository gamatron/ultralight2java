package net.gamatron.ujr.api.gpu;

/** Ultralight 1.4.0 packed command offsets, checked with C++ static_assert at build time.
 * Integer IDs/counts are uint32; matrices/vectors/scalars are float32; flags are single bytes.
 * This wire layout belongs to the 1.4.0 adapter, not an ABI promise for future SDK versions.
 */
public final class GPUCommandLayout {
    private GPUCommandLayout() {}
    public static final int SIZE = 794, TYPE = 0, STATE = 1;
    public static final int WIDTH = 1, HEIGHT = 5, TRANSFORM = 9;
    public static final int TEXTURING = 73, BLEND = 74, SHADER = 75;
    public static final int RENDER_BUFFER = 76, TEXTURE_1 = 80, TEXTURE_2 = 84, TEXTURE_3 = 88;
    public static final int SCALARS = 92, VECTORS = 124;
    public static final int CLIP_SIZE = 252, CLIPS = 253, SCISSOR = 765, SCISSOR_RECT = 766;
    public static final int GEOMETRY = 782, INDEX_COUNT = 786, INDEX_OFFSET = 790;
}
