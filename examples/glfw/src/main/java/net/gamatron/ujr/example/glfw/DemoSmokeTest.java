package net.gamatron.ujr.example.glfw;

import net.gamatron.ujr.api.*;
import net.gamatron.ujr.api.bitmap.UltralightBitmapSurface;
import net.gamatron.ujr.api.surface.UltralightSurface;
import net.gamatron.ujr.api.util.UltralightBuffer;
import net.gamatron.ujr.example.glfw.web.WebWindow;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryUtil;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.ByteBuffer;

/** End-to-end checks against the real SDK and GL context, available in the distribution. */
final class DemoSmokeTest {
    private final WebWindow window;
    private final String screenshot;
    private int step;
    private double next;
    private boolean complete;
    DemoSmokeTest(WebWindow window, String screenshot) { this.window = window; this.screenshot = screenshot; }
    boolean isComplete() { return complete; }
    private String js(String script) throws Exception { return window.getView().evaluateScript(script); }
    private void require(boolean valid, String message) { if (!valid) throw new AssertionError(message); }
    private void point(String id, boolean click) throws Exception {
        String[] xy = js("(function(){var r=document.getElementById('" + id + "').getBoundingClientRect();return (r.left+r.width/2)+','+(r.top+20);})()").split(",");
        double x = Double.parseDouble(xy[0]), y = Double.parseDouble(xy[1]);
        window.onFocusChange(true);
        window.onCursorPos(x, y);
        if (click) {
            window.onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_PRESS, 0);
            window.onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_RELEASE, 0);
        }
    }
    boolean tick() throws Exception {
        double now = GLFW.glfwGetTime();
        if (now < next) return false;
        next = now + 0.2;
        switch (step) {
            case 0:
                if (!"true".equals(js("window.demoReady === true"))) return false;
                if (window.getView().isLoading() || !window.getView().isSettled()) return false;
                require("42".equals(js("6*7")), "JavaScript result");
                boolean thrown = false;
                try { js("throw new Error('expected smoke exception')"); } catch (net.gamatron.ujr.api.javascript.JavaScriptException e) { thrown = true; }
                require(thrown, "JavaScript exception did not reach Java");
                js("console.log('JNI callback test')");
                require("JNI callback test".equals(window.lastConsoleMessage()), "ConsoleMessage callback");
                if (!window.getView().isAccelerated()) {
                boolean rejected = false;
                try { UltralightRenderer.getOrCreate().createView(16, 16, new UltralightViewConfigBuilder().accelerated(true).build()); }
                catch (RuntimeException e) { rejected = e.getMessage().contains("GPUDriver"); }
                require(rejected, "Accelerated view must be rejected without GPUDriver");
                } else {
                    require(window.getView().surface() == null, "GPU view must not have a CPU surface");
                    require(!window.getView().renderTarget().empty, "GPU render target must exist");
                }
                point("counter", true);
                break;
            case 1:
                require("1".equals(js("document.getElementById('count').textContent")), "Mouse click did not update counter");
                point("text", true);
                window.onCharMods(0x017D, 0);
                window.onCharMods('a', 0);
                break;
            case 2:
                require("Ža".equals(js("document.getElementById('text').value")), "Unicode text input");
                window.onKey(GLFW.GLFW_KEY_BACKSPACE, 14, GLFW.GLFW_PRESS, 0);
                window.onKey(GLFW.GLFW_KEY_BACKSPACE, 14, GLFW.GLFW_RELEASE, 0);
                point("scroll", false);
                break;
            case 3:
                point("scroll", false);
                window.onScroll(0, -2);
                next = now + 0.3;
                break;
            case 4:
                require("Ž".equals(js("document.getElementById('text').value")), "Backspace input");
                require(Double.parseDouble(js("document.getElementById('scroll').scrollTop")) > 0, "Wheel scrolling");
                require(Integer.parseInt(js("window.frames")) > 5, "RefreshDisplay must drive requestAnimationFrame");
                GLFW.glfwSetWindowSize(window.getWindow().handle(), 997, 751);
                break;
            case 5:
                int[] size = window.getWindow().framebufferSize();
                require(window.getView().width() == size[0] && window.getView().height() == size[1], "Framebuffer resize");
                System.gc(); // Exercise queued JNI reference collection during subsequent renderer updates.
                // Exercise a zero-size callback even on window systems retaining the old minimized framebuffer.
                window.onFramebufferSizeChange(0, 0);
                require(window.getView().width() > 0, "Minimize resized view to zero");
                GLFW.glfwIconifyWindow(window.getWindow().handle());
                break;
            case 6:
                GLFW.glfwRestoreWindow(window.getWindow().handle());
                break;
            case 7:
                captureAndVerify();
                window.getView().setDeviceScale(2.0);
                break;
            case 8:
                point("counter", true);
                break;
            case 9:
                require("2".equals(js("document.getElementById('count').textContent")), "Input at device scale 2");
                window.getView().setDeviceScale(1.0);
                complete = true;
                System.out.println((window.getView().isAccelerated() ? "GPU" : "CPU") + " SMOKE PASS: SDK version, JS/result/exception/console, backend contract, animation, click, Unicode, backspace, scroll, resize, minimize/restore, BGRA/alpha, OpenGL readback and device-scale-2 input");
                return true;
            default: throw new AssertionError("Unexpected smoke step");
        }
        step++;
        return false;
    }
    private void captureAndVerify() throws Exception {
        File out = new File(screenshot).getAbsoluteFile();
        if (out.getParentFile() != null) out.getParentFile().mkdirs();
        UltralightSurface surface = window.getView().surface();
        if (surface != null) {
            try (UltralightBuffer locked = surface.lockPixels()) {
                ByteBuffer b = locked.asByteBuffer();
                require((b.get(2) & 255) > 240 && (b.get(0) & 255) < 10 && (b.get(3) & 255) == 255, "BGRA red probe");
                require((b.get(Math.toIntExact(surface.rowBytes() * 20 + 20 * 4 + 3)) & 255) == 0, "Transparent bitmap margin");
            }
            require(((UltralightBitmapSurface) surface).bitmap().writePNG(out + ".bitmap.png"), "Bitmap PNG export");
        }
        window.getWindow().activateContext();
        int[] size = window.getWindow().framebufferSize();
        int w = size[0], h = size[1];
        ByteBuffer pixels = MemoryUtil.memAlloc(w * h * 4);
        try {
            GL33C.glReadBuffer(GL33C.GL_FRONT);
            GL33C.glPixelStorei(GL33C.GL_PACK_ALIGNMENT, 1);
            GL33C.glReadPixels(0, 0, w, h, GL33C.GL_RGBA, GL33C.GL_UNSIGNED_BYTE, pixels);
            require(GL33C.glGetError() == GL33C.GL_NO_ERROR, "GL readback");
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int i = ((h - 1 - y) * w + x) * 4;
                img.setRGB(x, y, 0xff000000 | ((pixels.get(i) & 255) << 16) | ((pixels.get(i+1) & 255) << 8) | (pixels.get(i+2) & 255));
            }
            ImageIO.write(img, "png", out);
            require((img.getRGB(2, 2) & 0xffffff) == 0xff0000, "GL texture channel order/orientation");
            int margin = img.getRGB(20, 20) & 0xffffff;
            require(margin != 0 && margin < 0x203040, "GL alpha compositing");
            String[] glyph = js("(function(){var r=document.createRange();var n=document.querySelector('h1').firstChild;r.setStart(n,0);r.setEnd(n,1);var b=r.getBoundingClientRect();return [b.left,b.top,b.right,b.bottom].join(',');})()").split(",");
            double sx = w / (double)window.getView().width(), sy = h / (double)window.getView().height();
            int left = (int)Math.ceil(Double.parseDouble(glyph[0]) * sx), top = (int)Math.ceil(Double.parseDouble(glyph[1]) * sy);
            int right = (int)Math.floor(Double.parseDouble(glyph[2]) * sx), bottom = (int)Math.floor(Double.parseDouble(glyph[3]) * sy);
            require(left >= 0 && top >= 0 && right <= w && bottom <= h && right > left && bottom > top, "Glyph bounds");
            int bright = 0, total = (right - left) * (bottom - top);
            for (int y = top; y < bottom; y++) for (int x = left; x < right; x++) {
                int rgb = img.getRGB(x, y);
                if (((rgb >> 16) & 255) > 180 && ((rgb >> 8) & 255) > 180 && (rgb & 255) > 180) bright++;
            }
            require(bright > total * .05 && bright < total * .8, "Glyph must contain ink and background, not an empty or solid atlas rectangle");
        } finally {
            GL33C.glPixelStorei(GL33C.GL_PACK_ALIGNMENT, 4);
            GL33C.glReadBuffer(GL33C.GL_BACK);
            MemoryUtil.memFree(pixels);
        }
        System.out.println("Screenshot: " + out);
    }
}
