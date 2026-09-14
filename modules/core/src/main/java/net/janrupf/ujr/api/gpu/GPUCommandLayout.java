package net.janrupf.ujr.api.gpu;

/** Ultralight 1.4.1 packed command offsets, checked with C++ static_assert at build time.
 * Integer IDs/counts are uint32; matrices/vectors/scalars are float32; flags are single bytes.
 * This wire layout belongs to the 1.4.1 adapter, not an ABI promise for future SDK versions.
 */
public final class GPUCommandLayout {
    private GPUCommandLayout() {}
    public static final int SIZE = 826, TYPE = 0, STATE = 1;
    public static final int WIDTH = 1, HEIGHT = 5, TRANSFORM = 9;
    public static final int TEXTURING = 73, BLEND = 74, SHADER = 75;
    public static final int RENDER_BUFFER = 76, TEXTURE_1 = 80, TEXTURE_2 = 84, TEXTURE_3 = 88;
    public static final int INTEGERS = 92, SCALARS = 124, VECTORS = 156;
    public static final int CLIP_SIZE = 284, CLIPS = 285, SCISSOR = 797, SCISSOR_RECT = 798;
    public static final int GEOMETRY = 814, INDEX_COUNT = 818, INDEX_OFFSET = 822;
}
