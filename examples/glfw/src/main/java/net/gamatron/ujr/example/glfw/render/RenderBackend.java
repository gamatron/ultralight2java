package net.gamatron.ujr.example.glfw.render;

import net.gamatron.ujr.api.UltralightView;

/** Demo presentation boundary. All methods run on the owner thread with its GL context current. */
public interface RenderBackend extends AutoCloseable {
    void initialize();
    void resize(UltralightView view, int width, int height);
    void render(UltralightView view, int framebufferWidth, int framebufferHeight);
    @Override void close();
}
