package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.nio.*;
import net.gamatron.ujr.api.gpu.*;

import static java.lang.foreign.ValueLayout.*;
import static net.gamatron.ujr.api.gpu.GPUCommandLayout.*;
import static net.gamatron.ujr.platform.ffm.Native.*;

/** CAPI_GPUDriver.h uses naturally aligned structures, unlike the packed C++ driver. */
final class Gpu {
    private static final StructLayout BUFFER = MemoryLayout.structLayout(JAVA_INT, JAVA_INT, JAVA_INT,
            JAVA_BOOLEAN, JAVA_BOOLEAN, MemoryLayout.paddingLayout(2));
    private static final StructLayout VERTICES = MemoryLayout.structLayout(JAVA_INT, JAVA_INT, ADDRESS);
    private static final StructLayout INDICES = MemoryLayout.structLayout(JAVA_INT, MemoryLayout.paddingLayout(4), ADDRESS);
    private static final StructLayout MATRIX = MemoryLayout.structLayout(MemoryLayout.sequenceLayout(16, JAVA_FLOAT));
    private static final StructLayout TARGET = MemoryLayout.structLayout(JAVA_BOOLEAN, MemoryLayout.paddingLayout(3),
            MemoryLayout.sequenceLayout(6, JAVA_INT), MemoryLayout.sequenceLayout(4, JAVA_FLOAT), JAVA_INT);
    private static final MethodHandle GET_TARGET = bind("ulViewGetRenderTarget", TARGET, ADDRESS);
    private static final MethodHandle PROJECT = bind("ulApplyProjection", MATRIX, MATRIX, JAVA_FLOAT, JAVA_FLOAT, JAVA_BOOLEAN);
    private static final int C_COMMAND_SIZE = 844;
    private final UltralightGPUDriver driver;
    private int textureId, bufferId, geometryId;

    Gpu(UltralightGPUDriver driver) { this.driver = driver; }

    static UltralightRenderTarget target(MemorySegment view) {
        try (var arena = Arena.ofConfined()) {
            var data = (MemorySegment) GET_TARGET.invoke(arena, view);
            var packed = ByteBuffer.allocate(42).order(ByteOrder.nativeOrder());
            packed.put(data.get(JAVA_BYTE, 0)).put(data.asSlice(4, 20).asByteBuffer());
            packed.put((byte) data.get(JAVA_INT, 24)).put(data.asSlice(28, 20).asByteBuffer());
            return new UltralightRenderTarget(packed.array());
        } catch (Throwable t) { throw failure(t); }
    }

    void install(Callbacks c) {
        Callbacks.install("ulPlatformSetGPUDriver",
                c.stub(_ -> { driver.beginSynchronize(); return null; }, null),
                c.stub(_ -> { driver.endSynchronize(); return null; }, null),
                c.stub(_ -> ++textureId, JAVA_INT),
                c.stub(this::texture, null, JAVA_INT, ADDRESS, JAVA_INT),
                c.stub(this::texture, null, JAVA_INT, ADDRESS, Surface.RECT),
                c.stub(a -> { driver.destroyTexture((int) a[0]); return null; }, null, JAVA_INT),
                c.stub(_ -> ++bufferId, JAVA_INT),
                c.stub(a -> {
                    var b = (MemorySegment) a[1];
                    driver.createRenderBuffer((int) a[0], b.get(JAVA_INT, 0), b.get(JAVA_INT, 4), b.get(JAVA_INT, 8));
                    return null;
                }, null, JAVA_INT, BUFFER),
                c.stub(a -> { driver.destroyRenderBuffer((int) a[0]); return null; }, null, JAVA_INT),
                c.stub(_ -> ++geometryId, JAVA_INT),
                c.stub(a -> geometry(a, true), null, JAVA_INT, VERTICES, INDICES),
                c.stub(a -> geometry(a, false), null, JAVA_INT, VERTICES, INDICES),
                c.stub(a -> { driver.destroyGeometry((int) a[0]); return null; }, null, JAVA_INT),
                c.stub(this::commands, null, INDICES),
                NULL);
    }

    private static ByteBuffer borrowed(Arena scope, MemorySegment data, long bytes) {
        return data.reinterpret(bytes, scope, null).asByteBuffer().order(ByteOrder.nativeOrder());
    }

    private Object texture(Object[] a) {
        int id = (int) a[0];
        var bitmap = (MemorySegment) a[1];
        int w = integer("ulBitmapGetWidth", bitmap);
        int h = integer("ulBitmapGetHeight", bitmap);
        int stride = integer("ulBitmapGetRowBytes", bitmap);
        int format = integer("ulBitmapGetFormat", bitmap);
        boolean locked = !bool("ulBitmapIsEmpty", bitmap);
        try (var scope = Arena.ofConfined()) {
            var pixels = locked ? borrowed(scope, ptr("ulBitmapLockPixels", bitmap), size("ulBitmapGetSize", bitmap)) : null;
            if (a[2] instanceof Integer flags) {
                driver.createTexture(id, w, h, stride, format, pixels, flags);
            } else {
                var dirty = (MemorySegment) a[2];
                driver.updateTexture(id, w, h, stride, format, pixels, dirty.get(JAVA_INT, 0),
                        dirty.get(JAVA_INT, 4), dirty.get(JAVA_INT, 8), dirty.get(JAVA_INT, 12));
            }
        } finally {
            if (locked) run("ulBitmapUnlockPixels", bitmap);
        }
        return null;
    }

    private Object geometry(Object[] a, boolean create) {
        var v = (MemorySegment) a[1];
        var i = (MemorySegment) a[2];
        try (var scope = Arena.ofConfined()) {
            var vertices = borrowed(scope, v.get(ADDRESS, 8), Integer.toUnsignedLong(v.get(JAVA_INT, 4)));
            var indices = borrowed(scope, i.get(ADDRESS, 8), Integer.toUnsignedLong(i.get(JAVA_INT, 0)));
            if (create) driver.createGeometry((int) a[0], v.get(JAVA_INT, 0), vertices, indices);
            else driver.updateGeometry((int) a[0], v.get(JAVA_INT, 0), vertices, indices);
        }
        return null;
    }

    private Object commands(Object[] args) throws Throwable {
        var list = (MemorySegment) args[0];
        int count = list.get(JAVA_INT, 0);
        if (count == 0) return null;
        var source = list.get(ADDRESS, 8).reinterpret(Math.multiplyExact(count, C_COMMAND_SIZE));
        try (var scope = Arena.ofConfined()) {
            var packed = scope.allocate(Math.multiplyExact(count, SIZE));
            for (int i = 0; i < count; i++) {
                var c = source.asSlice(i * C_COMMAND_SIZE, C_COMMAND_SIZE);
                var out = packed.asSlice(i * SIZE, SIZE);
                out.set(JAVA_BYTE, TYPE, c.get(JAVA_BYTE, 0));
                MemorySegment.copy(c, 4, out, WIDTH, RENDER_BUFFER - WIDTH);
                MemorySegment.copy(c, 84, out, RENDER_BUFFER, CLIPS - RENDER_BUFFER);
                MemorySegment.copy(c, 300, out, CLIPS, SCISSOR_RECT - CLIPS);
                MemorySegment.copy(c, 816, out, SCISSOR_RECT, SIZE - SCISSOR_RECT);
                if (c.get(JAVA_BYTE, 0) == 1) {
                    var projected = (MemorySegment) PROJECT.invoke(scope, c.asSlice(12, 64),
                            (float) c.get(JAVA_INT, 4), (float) c.get(JAVA_INT, 8), true);
                    MemorySegment.copy(projected, 0, out, TRANSFORM, 64);
                }
            }
            driver.updateCommandList(packed.asByteBuffer().order(ByteOrder.nativeOrder()));
        }
        return null;
    }
}
