package net.gamatron.ujr.example.glfw;

import net.gamatron.ujr.example.glfw.web.WebController;
import net.gamatron.ujr.example.glfw.web.WebWindow;
import net.gamatron.ujr.example.glfw.window.WindowController;
import org.lwjgl.glfw.GLFW;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Offline HTML demo. Pass --smoke-test to run integration checks and exit. */
public class GLFWExample {
    public static void main(String[] args) throws Exception {
        boolean smoke = false, gpu = false;
        String screenshot = "log/smoke.png";
        for (String arg : args) {
            if (arg.equals("--smoke-test")) smoke = true;
            else if (arg.equals("--gpu")) gpu = true;
            else if (arg.equals("--cpu")) gpu = false;
            else screenshot = arg;
        }
        try (WindowController windows = new WindowController();
             WebController web = new WebController(windows, gpu)) {
            WebWindow window = web.createWindow(1100, 800, "Ultralight 2.0.0-beta.2 / LWJGL 3.4.2 / " + (gpu ? "GPU" : "CPU") + " demo");
            try (InputStream html = GLFWExample.class.getResourceAsStream("/demo/index.html")) {
                if (html == null) throw new IllegalStateException("Missing bundled demo/index.html");
                String page = new String(html.readAllBytes(), StandardCharsets.UTF_8);
                page = page.replace("{{DESCRIPTION}}", gpu
                        ? "GPU render: Ultralight GPUDriver + LWJGL OpenGL. No CPU view bitmap."
                        : "CPU render: Ultralight bitmap + LWJGL OpenGL presentation.");
                page = page.replace("{{FOOTER}}", "Ultralight 2.0.0-beta.2 / " + (gpu ? "GPU" : "CPU") + " / Java + LWJGL 3.4.2");
                window.getView().loadHTML(page);
            }
            DemoSmokeTest checks = smoke ? new DemoSmokeTest(window, screenshot) : null;
            double deadline = GLFW.glfwGetTime() + 30;
            while (windows.windowsOpen()) {
                windows.processEvents();
                web.update();
                web.render();
                if (checks != null) {
                    if (checks.tick()) break;
                    if (GLFW.glfwGetTime() > deadline) throw new IllegalStateException("Smoke test timed out");
                }
            }
            if (checks != null && !checks.isComplete()) throw new IllegalStateException("Window closed before smoke test completed");
        }
        System.out.println("Ultralight demo: clean shutdown");
    }
}
