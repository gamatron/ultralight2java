package net.gamatron.ujr.example.glfw.web;

import net.gamatron.ujr.api.*;
import net.gamatron.ujr.core.UltralightJavaReborn;
import net.gamatron.ujr.core.platform.PlatformEnvironment;
import net.gamatron.ujr.example.glfw.window.WindowController;
import net.gamatron.ujr.example.glfw.bridge.FilesystemBridge;
import net.gamatron.ujr.example.glfw.bridge.GlfwClipboardBridge;
import net.gamatron.ujr.example.glfw.bridge.LoggerBridge;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

public class WebController implements AutoCloseable {
    private static final Logger LOGGER = LogManager.getLogger(WebController.class);

    private final WindowController windowController;
    private final Set<WebWindow> windows;
    private final UltralightJavaReborn ujr;
    private final net.gamatron.ujr.example.glfw.render.OpenGLGPUDriver gpu;


    public WebController(WindowController windowController) { this(windowController, false); }

    public WebController(WindowController windowController, boolean accelerated) {
        this.windowController = windowController;
        this.windows = new HashSet<>();

        // Load the platform and create the Ultralight Java Reborn instance
        PlatformEnvironment environment = PlatformEnvironment.load();
        LOGGER.info("Platform environment has been loaded!");

        ujr = new UltralightJavaReborn(environment);
        ujr.activate();
        LOGGER.info("Ultralight Java Reborn has been activated!");

        // Activate global bridge instances for Ultralight
        UltralightPlatform platform = UltralightPlatform.instance();
        String version = platform.version();
        LOGGER.info("Loaded Ultralight {} ({} rendering)", version, accelerated ? "GPU" : "CPU");
        if (!version.startsWith("1.4.0")) throw new IllegalStateException("Expected Ultralight 1.4.0, loaded " + version);
        windowController.activateRootContext();
        gpu = accelerated ? new net.gamatron.ujr.example.glfw.render.OpenGLGPUDriver() : null;
        platform.setGPUDriver(gpu);
        platform.usePlatformFontLoader();
        platform.setFilesystem(new FilesystemBridge());
        platform.setClipboard(new GlfwClipboardBridge());
        platform.setLogger(new LoggerBridge());

        platform.setConfig(
                new UltralightConfigBuilder()
                        .cachePath(System.getProperty("java.io.tmpdir") + File.separator + "ujr-example-glfw")
                        // Set a custom prefix to distinguish from other file systems
                        .resourcePathPrefix(FilesystemBridge.RESOURCE_PREFIX)
                        .build());
    }

    public void terminate() {
        LOGGER.debug("Cleaning up Ultralight Java Reborn...");
        for (WebWindow window : windows) { window.close(); }
        windows.clear();
        windowController.activateRootContext();
        try { ujr.cleanup(); } finally { if (gpu != null) gpu.close(); }
    }

    public WebWindow createWindow(long width, long height, String title) {
        // Create a new view for the window
        UltralightView view = UltralightRenderer.getOrCreate().createView((int) width, (int) height,
                new UltralightViewConfigBuilder()
                        .accelerated(gpu != null)
                        .transparent(true)
                        .build());

        WebWindow window = new WebWindow(this.windowController.createWindow(width, height, title), view,
                gpu == null ? new net.gamatron.ujr.example.glfw.render.CpuRenderBackend() : new net.gamatron.ujr.example.glfw.render.GpuRenderBackend(gpu));
        windows.add(window);
        int[] size = window.getWindow().framebufferSize();
        window.onFramebufferSizeChange(size[0], size[1]);

        return window;
    }

    public void update() {
        UltralightRenderer.getOrCreate().update();
    }

    public void render() {
        windowController.activateRootContext();
        UltralightRenderer.getOrCreate().refreshDisplay(0);
        UltralightRenderer.getOrCreate().render();

        for (WebWindow window : windows) {
            // Make sure to always start with the root context when drawing
            if (window.getWindow().isOpen()) {
                windowController.activateRootContext();
                window.renderToFramebuffer();
            }
        }

        // We also want to make sure that the root context is active after rendering
        windowController.activateRootContext();
    }

    @Override
    public void close() {
        terminate();
    }
}
