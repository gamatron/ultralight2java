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
}
