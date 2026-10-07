package net.gamatron.ujr.api.gpu;

/** Ultralight 2.0.0-beta.2 packed command offsets, checked with C++ static_assert at build time.
 * Integer IDs/counts are uint32; matrices/vectors/scalars are float32; flags are single bytes.
 * This wire layout belongs to the 2.0 adapter, not an ABI promise for future SDK versions.
 */
public final class GPUCommandLayout {
    private GPUCommandLayout() {}
    public static final int SIZE = 833, TYPE = 0, STATE = 1;
    public static final int WIDTH = 1, HEIGHT = 5, TRANSFORM = 9;
    public static final int TEXTURING = 73, BLEND = 74, BLEND_SRC = 75, BLEND_DST = 76, BLEND_EQUATION = 77, SHADER = 78;
    public static final int RENDER_BUFFER = 79, TEXTURE_1 = 83, TEXTURE_2 = 87, TEXTURE_3 = 91, TEXTURE_4 = 95;
    public static final int INTEGERS = 99, SCALARS = 131, VECTORS = 163;
    public static final int CLIP_SIZE = 291, CLIPS = 292, SCISSOR = 804, SCISSOR_RECT = 805;
    public static final int GEOMETRY = 821, INDEX_COUNT = 825, INDEX_OFFSET = 829;
}
