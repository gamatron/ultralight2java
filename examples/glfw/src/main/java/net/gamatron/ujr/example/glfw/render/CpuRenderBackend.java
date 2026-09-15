package net.gamatron.ujr.example.glfw.render;

import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.math.IntRect;
import net.gamatron.ujr.api.surface.UltralightSurface;
import net.gamatron.ujr.api.util.UltralightBuffer;
import net.gamatron.ujr.example.glfw.shaders.WebDrawParameters;
import org.lwjgl.opengl.GL33C;
import java.nio.ByteBuffer;

/** Ultralight paints on CPU; OpenGL only uploads and composites its premultiplied BGRA bitmap. */
public final class CpuRenderBackend implements RenderBackend {
    private WebDrawParameters draw;
    private int texture, width, height;

    @Override public void initialize() {
        if (draw != null) return;
        draw = new WebDrawParameters();
        texture = GL33C.glGenTextures();
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, texture);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MIN_FILTER, GL33C.GL_LINEAR);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MAG_FILTER, GL33C.GL_LINEAR);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_WRAP_S, GL33C.GL_CLAMP_TO_EDGE);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_WRAP_T, GL33C.GL_CLAMP_TO_EDGE);
    }

    @Override public void resize(UltralightView view, int width, int height) {
        if (width > 0 && height > 0) view.resize(width, height);
    }

    @Override public void render(UltralightView view, int framebufferWidth, int framebufferHeight) {
        UltralightSurface surface = view.surface();
        if (surface == null) throw new IllegalStateException("CPU renderer requires a bitmap surface");
        int w = Math.toIntExact(surface.width()), h = Math.toIntExact(surface.height());
        GL33C.glActiveTexture(GL33C.GL_TEXTURE0);
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, texture);
        IntRect dirty = surface.dirtyBounds();
        boolean resized = width != w || height != h;
        if (resized) {
            width = w; height = h;
            GL33C.glTexImage2D(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_RGBA8, w, h, 0,
                    GL33C.GL_BGRA, GL33C.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        }
        if (resized || !dirty.isEmpty()) {
            int x = resized ? 0 : dirty.getLeft(), y = resized ? 0 : dirty.getTop();
            int dw = resized ? w : dirty.width(), dh = resized ? h : dirty.height();
            try (UltralightBuffer lock = surface.lockPixels()) {
                ByteBuffer pixels = lock.asByteBuffer().duplicate();
                pixels.position(Math.toIntExact(y * surface.rowBytes() + x * 4L));
                GL33C.glPixelStorei(GL33C.GL_UNPACK_ALIGNMENT, 1);
                GL33C.glPixelStorei(GL33C.GL_UNPACK_ROW_LENGTH, Math.toIntExact(surface.rowBytes() / 4));
                try {
                    GL33C.glTexSubImage2D(GL33C.GL_TEXTURE_2D, 0, x, y, dw, dh,
                            GL33C.GL_BGRA, GL33C.GL_UNSIGNED_BYTE, pixels);
                } finally {
                    GL33C.glPixelStorei(GL33C.GL_UNPACK_ROW_LENGTH, 0);
                    GL33C.glPixelStorei(GL33C.GL_UNPACK_ALIGNMENT, 4);
                }
            }
            surface.clearDirtyBounds();
        }
        GL33C.glViewport(0, 0, framebufferWidth, framebufferHeight);
        GL33C.glClearColor(0.055f, 0.075f, 0.12f, 1f);
        GL33C.glClear(GL33C.GL_COLOR_BUFFER_BIT);
        GL33C.glEnable(GL33C.GL_BLEND);
        GL33C.glBlendFunc(GL33C.GL_ONE, GL33C.GL_ONE_MINUS_SRC_ALPHA);
        draw.activateShaderProgram();
        draw.setUniforms(0);
        GL33C.glDrawArrays(GL33C.GL_TRIANGLES, 0, 6);
        GL33C.glDisable(GL33C.GL_BLEND);
        int error = GL33C.glGetError();
        if (error != GL33C.GL_NO_ERROR) throw new IllegalStateException("OpenGL error: " + error);
    }

    @Override public void close() {
        if (draw != null) { draw.close(); draw = null; }
        if (texture != 0) { GL33C.glDeleteTextures(texture); texture = 0; }
    }
}
