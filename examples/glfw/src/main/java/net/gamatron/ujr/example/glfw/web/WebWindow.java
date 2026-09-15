package net.gamatron.ujr.example.glfw.web;

import net.gamatron.ujr.api.UltralightKeyEventBuilder;
import net.gamatron.ujr.api.UltralightMouseEventBuilder;
import net.gamatron.ujr.api.UltralightScrollEventBuilder;
import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.event.UlKeyEvent;
import net.gamatron.ujr.api.event.UlKeyEventType;
import net.gamatron.ujr.api.event.UlMouseButton;
import net.gamatron.ujr.api.event.UlScrollEventType;
import net.gamatron.ujr.example.glfw.web.listener.WebViewListener;
import net.gamatron.ujr.example.glfw.web.listener.WebViewLoadListener;
import net.gamatron.ujr.example.glfw.window.Window;
import net.gamatron.ujr.example.glfw.render.CpuRenderBackend;
import net.gamatron.ujr.example.glfw.render.RenderBackend;
import net.gamatron.ujr.example.glfw.window.WindowStateListener;
import org.lwjgl.glfw.GLFW;

/**
 * Composite wrapper around a GLFW window and an Ultralight view
 * that allows for easy rendering of the view to the window.
 */
public class WebWindow implements WindowStateListener, AutoCloseable {
    private final Window inner;
    private final UltralightView view;

    private final RenderBackend backend;
    private boolean closed;
    private final WebViewListener listener;

    private double mouseX;
    private double mouseY;

    public WebWindow(Window inner, UltralightView view, RenderBackend backend) {
        this.backend = backend;
        this.inner = inner;
        this.view = view;

        // Make sure we receive all events
        this.inner.setStateListener(this);
        this.listener = new WebViewListener(this);
        this.view.setViewListener(listener);
        this.view.setLoadListener(new WebViewLoadListener());
    }

    public void renderToFramebuffer() {
        int[] size = inner.framebufferSize();
        if (size[0] <= 0 || size[1] <= 0) return;
        inner.activateContext();
        backend.initialize();
        backend.render(view, size[0], size[1]);
        inner.swapBuffers();
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        inner.activateContext();
        backend.close();
        inner.close();
    }

    public String lastConsoleMessage() { return listener.lastConsoleMessage(); }

    public UltralightView getView() {
        return view;
    }

    public Window getWindow() {
        return inner;
    }

    @Override
    public void onFramebufferSizeChange(int width, int height) {
        if (width <= 0 || height <= 0) return;
        int[] logical = inner.windowSize();
        if (logical[0] <= 0 || logical[1] <= 0) return;
        view.setDeviceScale((double) width / logical[0]);
        backend.resize(view, width, height);
    }

    @Override
    public void onCursorPos(double x, double y) {
        this.mouseX = x;
        this.mouseY = y;

        // We need mouse buttons here in order for drag events to properly work
        UlMouseButton button = UlMouseButton.NONE;
        if (inner.isMouseDown(GLFW.GLFW_MOUSE_BUTTON_LEFT)) {
            button = UlMouseButton.LEFT;
        } else if (inner.isMouseDown(GLFW.GLFW_MOUSE_BUTTON_RIGHT)) {
            button = UlMouseButton.RIGHT;
        } else if (inner.isMouseDown(GLFW.GLFW_MOUSE_BUTTON_MIDDLE)) {
            button = UlMouseButton.MIDDLE;
        }

        view.fireMouseEvent(
                UltralightMouseEventBuilder.moved()
                        .x((int) x)
                        .y((int) y)
                        .button(button)
                        .build()
        );
    }

    @Override
    public void onMouseButton(int button, int action, int mods) {
        UlMouseButton ulButton;

        switch (button) {
            case GLFW.GLFW_MOUSE_BUTTON_LEFT:
                ulButton = UlMouseButton.LEFT;
                break;

            case GLFW.GLFW_MOUSE_BUTTON_RIGHT:
                ulButton = UlMouseButton.RIGHT;
                break;

            case GLFW.GLFW_MOUSE_BUTTON_MIDDLE:
                ulButton = UlMouseButton.MIDDLE;
                break;

            default:
                return;
        }

        UltralightMouseEventBuilder builder;

        if (action == GLFW.GLFW_PRESS) {
            builder = UltralightMouseEventBuilder.down(ulButton);
        } else if (action == GLFW.GLFW_RELEASE) {
            builder = UltralightMouseEventBuilder.up(ulButton);
        } else {
            return;
        }

        view.fireMouseEvent(
                builder
                        .x((int) this.mouseX)
                        .y((int) this.mouseY)
                        .build()
        );
    }

    @Override
    public void onScroll(double x, double y) {
        // The 50 down below is an arbitrary value that seems to work well,
        // feel free to adjust this value as "scroll sensitivity"

        view.fireScrollEvent(
                new UltralightScrollEventBuilder(UlScrollEventType.BY_PIXEL)
                        .deltaX((int) (x * 50))
                        .deltaY((int) (y * 50))
                        .build()
        );
    }

    @Override
    public void onCharMods(int codepoint, int mods) {
        String text = new String(Character.toChars(codepoint));

        view.fireKeyEvent(
                UltralightKeyEventBuilder.character()
                        .unmodifiedText(text)
                        .text(text)
                        .build()
        );
    }

    @Override
    public void onKey(int key, int scancode, int action, int mods) {
        UltralightKeyEventBuilder builder;

        if (action == GLFW.GLFW_PRESS || action == GLFW.GLFW_REPEAT) {
            builder = UltralightKeyEventBuilder.rawDown();
        } else if (action == GLFW.GLFW_RELEASE) {
            builder = UltralightKeyEventBuilder.up();
        } else {
            return;
        }

        builder.autoRepeat(action == GLFW.GLFW_REPEAT).nativeKeyCode(scancode)
                .virtualKeyCode(KeyboardTranslator.glfwKeyToUltralight(key))
                .keyIdentifier(UlKeyEvent.keyIdentifierFromVirtualKeyCode(builder.virtualKeyCode))
                .modifiers(KeyboardTranslator.glfwModifiersToUltralight(mods));


        view.fireKeyEvent(builder.build());

        // Manually synthesize enter and tab
        if (builder.type == UlKeyEventType.RAW_DOWN && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_TAB)) {
            view.fireKeyEvent(
                    UltralightKeyEventBuilder.character()
                            .unmodifiedText(key == GLFW.GLFW_KEY_ENTER ? "\n" : "\t")
                            .text(key == GLFW.GLFW_KEY_ENTER ? "\n" : "\t")
            );
        }
    }

    @Override
    public void onFocusChange(boolean isFocused) {
        if (isFocused) {
            view.focus();
        } else {
            view.unfocus();
        }
    }
}
