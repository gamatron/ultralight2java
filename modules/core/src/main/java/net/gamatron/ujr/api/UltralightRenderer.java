package net.gamatron.ujr.api;

import net.gamatron.ujr.api.config.UlViewConfig;
import net.gamatron.ujr.api.logger.UltralightLogger;
import net.gamatron.ujr.core.platform.abstraction.UlRenderer;
import net.gamatron.ujr.core.platform.abstraction.UlSession;

import java.net.InetAddress;

/**
 * This class manages the lifetime of all Views ({@link UltralightView}) and coordinates
 * painting, network requests, and event dispatch.
 */
public class UltralightRenderer implements AutoCloseable {
    public void setGCListener(net.gamatron.ujr.api.listener.UltralightGCListener listener) { renderer.setGCListener(listener); }
    public net.gamatron.ujr.api.listener.UltralightGCListener gcListener() { return renderer.gcListener(); }
    public net.gamatron.ujr.api.listener.UltralightGCInfo gcStatus() { return renderer.gcStatus(); }

    /** Post from any thread. Runs once on the renderer thread during a future update(). */
    public void postTask(Runnable task) { renderer.postTask(task); }
    /** Minimum delay in milliseconds; delivery waits for update(), not a background timer. */
    public void postDelayedTask(double delayMillis, Runnable task) { renderer.postDelayedTask(delayMillis, task); }
    // Cache the instance per thread, as only one can exist
    private static final ThreadLocal<UltralightRenderer> THREAD_INSTANCE = new ThreadLocal<>();

    // TODO: Adjust references in the documentation once the other classes are implemented

    /**
     * Create the Ultralight Renderer directly.
     * <p>
     * You should set up your {@link net.gamatron.ujr.api.config.UlConfig},
     * {@link net.gamatron.ujr.api.filesystem.UltralightFilesystem}, font loader, surface-factories, and
     * gpu-drivers before calling this function.
     *
     * @return the created Ultralight Renderer
     */
    public static UltralightRenderer getOrCreate() {
        UltralightRenderer instance = THREAD_INSTANCE.get();
        if (instance != null) {
            return instance;
        }

        // If no instance is active, create a new one
        instance = new UltralightRenderer(UltralightPlatform.instance().createRenderer());

        THREAD_INSTANCE.set(instance);

        return instance;
    }

    private final UlRenderer renderer;

    private UltralightRenderer(UlRenderer renderer) {
        this.renderer = renderer;
    }

    /** Internal lifecycle hook used when the active environment is closed. */
    public static void clearThreadInstance() {
        THREAD_INSTANCE.remove();
    }

    /**
     * Create a Session to store local data in (such as cookies, local storage,
     * application cache, indexed db, etc).
     * <p>
     * A default, persistent Session is already created for you. You only need to call this
     * if you want to create private, in-memory session or use a separate session for each
     * View.
     *
     * @param isPersistent whether to store the session on disk, persistent sessions
     *                     will be written to the path set in {@link net.gamatron.ujr.api.config.UlConfig#cachePath}
     * @param name         a unique name for this session, this will be used to generate a unique disk
     *                     path for persistent sessions.
     * @return the created session
     */
    public UltralightSession createSession(boolean isPersistent, String name) {
        return new UltralightSession(renderer.createSession(isPersistent, name));
    }

    /**
     * Retrieves the default Session. This session is persistent (backed to disk) and has the name
     * "default".
     *
     * @return the default session
     */
    public UltralightSession defaultSession() {
        return new UltralightSession(renderer.defaultSession());
    }

    /**
     * Create a new View.
     *
     * @param width  the initial width, in pixels
     * @param height the initial height, in pixels
     * @param config configuration details for the View
     * @return the created view
     */
    public UltralightView createView(int width, int height, UlViewConfig config) {
        return createView(width, height, config, null);
    }

    /**
     * Create a new View.
     *
     * @param width   the initial width, in pixels
     * @param height  the initial height, in pixels
     * @param config  configuration details for the View
     * @param session the session to store local data in, or null if the default session should be used
     * @return the created view
     */
    public UltralightView createView(int width, int height, UlViewConfig config, UltralightSession session) {
        UlSession sessionImplementation = null;
        if (session != null) {
            sessionImplementation = session.getImplementation();
        }

        return new UltralightView(renderer.createView(width, height, config, sessionImplementation));
    }

    /**
     * Update timers and dispatch internal callbacks. You should call this often
     * from your main application loop.
     */
    public void update() {
        renderer.update();
    }

    /** Advance display animations, smooth scrolling and requestAnimationFrame before render. */
    public void refreshDisplay(long displayId) { renderer.refreshDisplay(displayId); }

    /**
     * Render all active views to their respective render-targets/surfaces.
     * <p>
     * You should call this once per frame (usually in synchrony with the
     * monitor's refresh rate).
     * <p>
     * Views are only repainted if they actually need painting.
     */
    public void render() {
        renderer.render();
    }

    /**
     * Render only the specified views to their respective render-targets/surfaces.
     * <p>
     * You should call this once per frame (usually in synchrony with the
     * monitor's refresh rate).
     * <p>
     * Views are only repainted if they actually need painting.
     *
     * @param views the views to render
     */
    public void renderOnly(UltralightView... views) {
        renderer.renderOnly(views);
    }

    /**
     * Attempt to release as much memory as possible. Don't call this from any
     * callbacks or driver code.
     */
    public void purgeMemory() {
        renderer.purgeMemory();
    }

    /**
     * Print detailed memory usage statistics to the log.
     * <p>
     * (see {@link UltralightPlatform#setLogger(UltralightLogger)})
     */
    public void logMemoryUsage() {
        renderer.logMemoryUsage();
    }

    /**
     * Start the remote inspector server, Views that are loaded into this renderer
     * will be able to be remotely inspected either locally (another app on same machine) or
     * remotely (over the network) by navigating a View to inspector://ADDRESS:PORT
     *
     * @param address the address to listen on
     * @param port    the port to listen on
     * @return whether the server started successfully or not
     */
    public boolean startRemoteInspectorServer(InetAddress address, int port) {
        return renderer.startRemoteInspectorServer(address, port);
    }

    /**
     * Describe the details of a gamepad, to be used with FireGamepadEvent and related
     * events below. This can be called multiple times with the same index if the details change.
     *
     * @param index       the unique index (or "connection slot") of the gamepad. For example,
     *                    controller #1 would be "1", controller #2 would be "2" and so on.
     * @param id          a string ID representing the device, this will be made available
     *                    in JavaScript as {@code gamepad.id}
     * @param axisCount   the number of axes on the device.
     * @param buttonCount the number of buttons on the device.
     */
    public void setGamepadDetails(long index, String id, long axisCount, long buttonCount) {
        renderer.setGamepadDetails(index, id, axisCount, buttonCount);
    }

    @Override
    public void close() {
        renderer.close();
        THREAD_INSTANCE.remove();
    }

    /** Deliver a connection change on the renderer thread after describing the slot. */
    public void fireGamepadEvent(net.gamatron.ujr.api.event.UlGamepadEvent event) { renderer.fireGamepadEvent(event); }
    /** Deliver an axis change for a connected slot on the renderer thread. */
    public void fireGamepadAxisEvent(net.gamatron.ujr.api.event.UlGamepadAxisEvent event) { renderer.fireGamepadAxisEvent(event); }
    /** Deliver a button change for a connected slot on the renderer thread. */
    public void fireGamepadButtonEvent(net.gamatron.ujr.api.event.UlGamepadButtonEvent event) { renderer.fireGamepadButtonEvent(event); }


    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof UltralightRenderer)) {
            return false;
        }

        return renderer.equals(((UltralightRenderer) obj).renderer);
    }

    @Override
    public int hashCode() {
        return renderer.hashCode();
    }
    // BEGIN GENERATED SDK 2 ACCESSORS
    /** SDK 2 binding for {@code Renderer::RefreshDisplay}. */
    public void refreshDisplay(long displayId, double targetTimestamp) { renderer.refreshDisplay(displayId, targetTimestamp); }
    /** SDK 2 binding for {@code Renderer::SetDisplayRefreshRate}. */
    public void setDisplayRefreshRate(long displayId, double rate) { renderer.setDisplayRefreshRate(displayId, rate); }
    /** SDK 2 binding for {@code Renderer::display_refresh_rate}. */
    public double displayRefreshRate(long displayId) { return renderer.displayRefreshRate(displayId); }
    /** SDK 2 binding for {@code Renderer::SetDisplayUsesCustomClock}. */
    public void setDisplayUsesCustomClock(long displayId, boolean enabled) { renderer.setDisplayUsesCustomClock(displayId, enabled); }
    /** SDK 2 binding for {@code Renderer::display_uses_custom_clock}. */
    public boolean displayUsesCustomClock(long displayId) { return renderer.displayUsesCustomClock(displayId); }
    /** SDK 2 binding for {@code Renderer::GetMemoryUsage}. */
    public String getMemoryUsage() { return renderer.getMemoryUsage(); }
    /** SDK 2 binding for {@code Renderer::set_system_color_scheme}. */
    public void setSystemColorScheme(net.gamatron.ujr.api.config.UlColorScheme scheme) { renderer.setSystemColorScheme(scheme); }
    /** SDK 2 binding for {@code Renderer::system_color_scheme}. */
    public net.gamatron.ujr.api.config.UlColorScheme systemColorScheme() { return renderer.systemColorScheme(); }
    /** SDK 2 binding for {@code Renderer::Recycle}. */
    public void recycle(net.gamatron.ujr.api.config.UlRecycleMode mode, net.gamatron.ujr.api.config.UlCodeDropMode code) { renderer.recycle(mode, code); }
    /** SDK 2 binding for {@code Renderer::CollectNow}. */
    public void collectNow(net.gamatron.ujr.api.config.UlCodeDropMode code, boolean sync) { renderer.collectNow(code, sync); }
    /** SDK 2 binding for {@code Renderer::BeginRenderTrace}. */
    public boolean beginRenderTrace(String path, boolean verbose) { return renderer.beginRenderTrace(path, verbose); }
    /** SDK 2 binding for {@code Renderer::EndRenderTrace}. */
    public void endRenderTrace() { renderer.endRenderTrace(); }
    /** SDK 2 binding for {@code Renderer::is_render_trace_active}. */
    public boolean isRenderTraceActive() { return renderer.isRenderTraceActive(); }
    /** SDK 2 binding for {@code Renderer::SetMockScrollbarsEnabled}. */
    public void setMockScrollbarsEnabled(boolean enabled) { renderer.setMockScrollbarsEnabled(enabled); }
    /** SDK 2 binding for {@code Renderer::SetAllowAnySSLCertificate}. */
    public void setAllowAnySSLCertificate(boolean allow) { renderer.setAllowAnySSLCertificate(allow); }
    /** SDK 2 binding for {@code Renderer::GetHeapDiagnostics}. */
    public String getHeapDiagnostics() { return renderer.getHeapDiagnostics(); }
    /** SDK 2 binding for {@code Renderer::DumpHeapSnapshot}. */
    public String dumpHeapSnapshot(String path) { return renderer.dumpHeapSnapshot(path); }
    // END GENERATED SDK 2 ACCESSORS
}
