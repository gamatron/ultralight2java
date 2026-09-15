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
    void updateTexture(int id, int width, int height, int rowBytes, int format, ByteBuffer pixels);
    void destroyTexture(int id);
    void createRenderBuffer(int id, int textureId, int width, int height);
    void destroyRenderBuffer(int id);
    /** format: 0 = 20-byte path vertices, 1 = 140-byte quad vertices. Indices are uint32. */
    void createGeometry(int id, int format, ByteBuffer vertices, ByteBuffer indices);
    void updateGeometry(int id, int format, ByteBuffer vertices, ByteBuffer indices);
    void destroyGeometry(int id);
    /** Packed Ultralight 1.4.0 Command records, native byte order, 794 bytes each.
     * GPUState.transform has already been projected for OpenGL offscreen rendering (flip_y=true).
     * See GPUCommandLayout. Process now or copy before returning; do not retain this buffer.
     */
    void updateCommandList(ByteBuffer commands);
}
