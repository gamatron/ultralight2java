package net.gamatron.ujr.core.platform.abstraction;

import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.config.UlViewConfig;

import java.net.InetAddress;

public interface UlRenderer extends AutoCloseable {
    UlSession createSession(boolean isPersistent, String name);

    UlSession defaultSession();

    UlView createView(int width, int height, UlViewConfig config, UlSession session);

    void update();

    default void refreshDisplay(long displayId) { throw new UnsupportedOperationException("Display refresh not supported by provider"); }

    void render();

    void renderOnly(UltralightView[] views);

    void purgeMemory();

    void logMemoryUsage();

    boolean startRemoteInspectorServer(InetAddress address, int port);

    void setGamepadDetails(long index, String id, long axisCount, long buttonCount);

    @Override
    void close();
    // BEGIN GENERATED SDK 2 ACCESSORS
    /** SDK 2 binding for {@code Renderer::RefreshDisplay}. */
    default void refreshDisplay(long displayId, double targetTimestamp) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::SetDisplayRefreshRate}. */
    default void setDisplayRefreshRate(long displayId, double rate) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::display_refresh_rate}. */
    default double displayRefreshRate(long displayId) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::SetDisplayUsesCustomClock}. */
    default void setDisplayUsesCustomClock(long displayId, boolean enabled) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::display_uses_custom_clock}. */
    default boolean displayUsesCustomClock(long displayId) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::GetMemoryUsage}. */
    default String getMemoryUsage() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::set_system_color_scheme}. */
    default void setSystemColorScheme(net.gamatron.ujr.api.config.UlColorScheme scheme) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::system_color_scheme}. */
    default net.gamatron.ujr.api.config.UlColorScheme systemColorScheme() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::Recycle}. */
    default void recycle(net.gamatron.ujr.api.config.UlRecycleMode mode, net.gamatron.ujr.api.config.UlCodeDropMode code) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::CollectNow}. */
    default void collectNow(net.gamatron.ujr.api.config.UlCodeDropMode code, boolean sync) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::BeginRenderTrace}. */
    default boolean beginRenderTrace(String path, boolean verbose) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::EndRenderTrace}. */
    default void endRenderTrace() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::is_render_trace_active}. */
    default boolean isRenderTraceActive() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::SetMockScrollbarsEnabled}. */
    default void setMockScrollbarsEnabled(boolean enabled) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::SetAllowAnySSLCertificate}. */
    default void setAllowAnySSLCertificate(boolean allow) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::GetHeapDiagnostics}. */
    default String getHeapDiagnostics() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code Renderer::DumpHeapSnapshot}. */
    default String dumpHeapSnapshot(String path) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    // END GENERATED SDK 2 ACCESSORS
}
