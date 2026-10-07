package net.gamatron.ujr.api.gpu;

import java.nio.ByteBuffer;

/** GPU callbacks on the renderer thread. Install before creating the renderer.
 * Buffers are borrowed, read-only in intent, and valid only until the callback returns.
 * Upload synchronously or make a deep copy. IDs are unsigned 32-bit values, with zero reserved.
 * Close the application driver only AFTER closing the Ultralight environment.
 */
public interface UltralightGPUDriver {
    void beginSynchronize();
    void endSynchronize();
    /** format: 0 = alpha8, 1 = premultiplied BGRA8. Null pixels denotes a render-target texture. */
    void createTexture(int id, int width, int height, int rowBytes, int format, ByteBuffer pixels);
    /** SDK 2 texture flags. Legacy drivers can accept single-sample, immutable textures. */
    default void createTexture(int id, int width, int height, int rowBytes, int format, ByteBuffer pixels, int flags) {
        if ((flags & 2) != 0) throw new UnsupportedOperationException("Multisampled textures are unsupported");
        createTexture(id, width, height, rowBytes, format, pixels);
    }
    void updateTexture(int id, int width, int height, int rowBytes, int format, ByteBuffer pixels);
    /** The bitmap is complete; dirty bounds identify the region that changed. */
    default void updateTexture(int id, int width, int height, int rowBytes, int format, ByteBuffer pixels,
                               int left, int top, int right, int bottom) {
        updateTexture(id, width, height, rowBytes, format, pixels);
    }
    void destroyTexture(int id);
    void createRenderBuffer(int id, int textureId, int width, int height);
    void destroyRenderBuffer(int id);
    /** format: 0 = 20-byte path vertices, 1 = 140-byte quad vertices. Indices are uint32. */
    void createGeometry(int id, int format, ByteBuffer vertices, ByteBuffer indices);
    void updateGeometry(int id, int format, ByteBuffer vertices, ByteBuffer indices);
    void destroyGeometry(int id);
    /** Packed Ultralight 2.0 Command records, native byte order, 833 bytes each.
     * GPUState.transform has already been projected for OpenGL offscreen rendering (flip_y=true).
     * See GPUCommandLayout. Process now or copy before returning; do not retain this buffer.
     */
    void updateCommandList(ByteBuffer commands);
}
