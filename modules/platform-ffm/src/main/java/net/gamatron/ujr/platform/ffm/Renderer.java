package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.net.InetAddress;
import java.util.*;
import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.config.UlViewConfig;
import net.gamatron.ujr.core.platform.abstraction.*;

import static java.lang.foreign.ValueLayout.*;
import static net.gamatron.ujr.platform.ffm.Native.*;

final class Renderer extends Resource implements UlRenderer {
    private static final MethodHandle UPDATE = bind("ulUpdate", null, ADDRESS);
    private static final MethodHandle REFRESH_DISPLAY = bind("ulRefreshDisplay", null, ADDRESS, JAVA_INT);
    private static final MethodHandle REFRESH_DISPLAY_WITH_TIMESTAMP = bind(
            "ulRefreshDisplayWithTimestamp", null, ADDRESS, JAVA_INT, JAVA_DOUBLE);
    private static final MethodHandle SET_DISPLAY_REFRESH_RATE = bind(
            "ulRendererSetDisplayRefreshRate", null, ADDRESS, JAVA_INT, JAVA_DOUBLE);
    private static final MethodHandle GET_DISPLAY_REFRESH_RATE = bind(
            "ulRendererGetDisplayRefreshRate", JAVA_DOUBLE, ADDRESS, JAVA_INT);
    private static final MethodHandle RENDER = bind("ulRender", null, ADDRESS);
    private final boolean gpu;
    final Set<Resource> children = new LinkedHashSet<>();

    Renderer(Platform platform, MemorySegment pointer, boolean gpu) {
        super(platform, pointer, "ulDestroyRenderer");
        this.gpu = gpu;
    }

    @Override void beforeDestroy() {
        for (var child : List.copyOf(children).reversed()) child.close();
        if (gpu) run("ulUpdate", handle());
        run("ulPurgeMemory", handle());
        // Submit queued resource deletions while the driver callbacks are still valid.
        if (gpu) run("ulRender", handle());
    }

    @Override void afterDestroy() { platform.rethrow(); }

    private final class Session extends Resource implements UlSession {
        Session(MemorySegment value, boolean owned) {
            super(Renderer.this.platform, value, owned ? "ulDestroySession" : null);
            children.add(this);
        }

        @Override public boolean isPersistent() { return bool("ulSessionIsPersistent", handle()); }
        @Override public String name() { return read(ptr("ulSessionGetName", handle())); }
        @Override public long id() { return size("ulSessionGetId", handle()); }
        @Override public String diskPath() { return read(ptr("ulSessionGetDiskPath", handle())); }
        @Override void afterDestroy() { children.remove(this); }
    }

    @Override public UlSession createSession(boolean persistent, String name) {
        try (var arena = Arena.ofConfined()) {
            return new Session(ptr("ulCreateSession", handle(), persistent, string(arena, name)), true);
        }
    }

    @Override public UlSession defaultSession() { return new Session(ptr("ulDefaultSession", handle()), false); }

    @Override public UlView createView(int width, int height, UlViewConfig settings, UlSession session) {
        var renderer = handle();
        if (width <= 0 || height <= 0) throw new IllegalArgumentException("Invalid view dimensions");
        if (settings.isAccelerated && !gpu) throw new IllegalStateException("Install a GPU driver first");
        if (session != null && !children.contains(session)) throw new IllegalArgumentException("Foreign session");
        var config = Config.create(settings);
        try {
            var value = ptr("ulCreateView", renderer, width, height, config,
                    session == null ? NULL : ((Session) session).handle());
            var view = new View(this, value);
            children.add(view);
            platform.rethrow();
            return view;
        } finally {
            run("ulDestroyViewConfig", config);
        }
    }

    @Override public void update() {
        try { UPDATE.invokeExact(handle()); } catch (Throwable t) { throw failure(t); }
        platform.rethrow();
    }
    @Override public void refreshDisplay(long id) {
        try { REFRESH_DISPLAY.invokeExact(handle(), Config.uint(id)); } catch (Throwable t) { throw failure(t); }
        platform.rethrow();
    }
    @Override public void refreshDisplay(long id, double target) {
        try { REFRESH_DISPLAY_WITH_TIMESTAMP.invokeExact(handle(), Config.uint(id), target); }
        catch (Throwable t) { throw failure(t); }
        platform.rethrow();
    }
    @Override public void setDisplayRefreshRate(long id, double rate) {
        try { SET_DISPLAY_REFRESH_RATE.invokeExact(handle(), Config.uint(id), rate); }
        catch (Throwable t) { throw failure(t); }
    }
    @Override public double displayRefreshRate(long id) {
        try { return (double) GET_DISPLAY_REFRESH_RATE.invokeExact(handle(), Config.uint(id)); }
        catch (Throwable t) { throw failure(t); }
    }
    @Override public void render() {
        try { RENDER.invokeExact(handle()); } catch (Throwable t) { throw failure(t); }
        platform.rethrow();
    }
    @Override public void renderOnly(UltralightView[] views) {
        try (var arena = Arena.ofConfined()) {
            var pointers = arena.allocate(ADDRESS, views.length);
            for (int i = 0; i < views.length; i++) {
                var view = (View) views[i].getImplementation();
                if (!children.contains(view)) throw new IllegalArgumentException("Foreign view");
                pointers.setAtIndex(ADDRESS, i, view.handle());
            }
            run("ulRenderOnly", handle(), pointers, (long) views.length);
            platform.rethrow();
        }
    }
    @Override public void purgeMemory() { run("ulPurgeMemory", handle()); }
    @Override public void logMemoryUsage() { run("ulLogMemoryUsage", handle()); }
    @Override public boolean startRemoteInspectorServer(InetAddress address, int port) {
        try (var arena = Arena.ofConfined()) {
            return bool("ulStartRemoteInspectorServer", handle(), arena.allocateFrom(address.getHostAddress()), port);
        }
    }
    @Override public void setGamepadDetails(long index, String id, long axes, long buttons) {
        try (var arena = Arena.ofConfined()) {
            run("ulSetGamepadDetails", handle(), Config.uint(index), string(arena, id), Config.uint(axes), Config.uint(buttons));
        }
    }
}
