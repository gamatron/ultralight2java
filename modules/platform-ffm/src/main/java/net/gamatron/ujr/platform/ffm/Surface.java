package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.*;
import java.nio.ByteBuffer;
import net.gamatron.ujr.api.math.IntRect;
import net.gamatron.ujr.api.surface.UltralightSurface;
import net.gamatron.ujr.api.util.UltralightBuffer;

import static java.lang.foreign.ValueLayout.*;
import static net.gamatron.ujr.platform.ffm.Native.*;

final class Surface implements UltralightSurface {
    static final StructLayout RECT = MemoryLayout.structLayout(JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT);
    private final View view;
    private Pixels pixels;

    Surface(View view) { this.view = view; }
    private MemorySegment handle() { return ptr("ulViewGetSurface", view.handle()); }
    @Override public long width() { return Integer.toUnsignedLong(integer("ulSurfaceGetWidth", handle())); }
    @Override public long height() { return Integer.toUnsignedLong(integer("ulSurfaceGetHeight", handle())); }
    @Override public long rowBytes() { return Integer.toUnsignedLong(integer("ulSurfaceGetRowBytes", handle())); }
    @Override public long size() { return Native.size("ulSurfaceGetSize", handle()); }

    final class Pixels implements UltralightBuffer {
        private final Arena scope = Arena.ofConfined();
        private final MemorySegment bytes = ptr("ulSurfaceLockPixels", handle()).reinterpret(size(), scope, null);
        @Override public ByteBuffer asByteBuffer() { return bytes.asByteBuffer(); }
        @Override public void close() {
            if (pixels != this) return;
            run("ulSurfaceUnlockPixels", handle());
            scope.close();
            pixels = null;
        }
    }

    void unlock() { if (pixels != null) pixels.close(); }
    void checkUnlocked() { if (pixels != null) throw new IllegalStateException("Pixels locked"); }
    @Override public UltralightBuffer lockPixels() { checkUnlocked(); return pixels = new Pixels(); }
    @Override public void resize(long width, long height) {
        checkUnlocked();
        run("ulSurfaceResize", handle(), Config.uint(width), Config.uint(height));
    }
    @Override public void clearDirtyBounds() { run("ulSurfaceClearDirtyBounds", handle()); }
    @Override public void setDirtyBounds(IntRect r) {
        try (var arena = Arena.ofConfined()) {
            var data = arena.allocateFrom(JAVA_INT, r.getLeft(), r.getTop(), r.getRight(), r.getBottom());
            bind("ulSurfaceSetDirtyBounds", null, ADDRESS, RECT).invokeExact(handle(), data);
        } catch (Throwable t) { throw failure(t); }
    }
    @Override public IntRect dirtyBounds() {
        try (var arena = Arena.ofConfined()) {
            var data = (MemorySegment) bind("ulSurfaceGetDirtyBounds", RECT, ADDRESS).invoke(arena, handle());
            return new IntRect(data.get(JAVA_INT, 0), data.get(JAVA_INT, 4), data.get(JAVA_INT, 8), data.get(JAVA_INT, 12));
        } catch (Throwable t) { throw failure(t); }
    }
}
