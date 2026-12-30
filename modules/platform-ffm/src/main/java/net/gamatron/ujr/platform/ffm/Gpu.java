package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.nio.*;
import net.gamatron.ujr.api.gpu.*;

import static java.lang.foreign.ValueLayout.*;
import static net.gamatron.ujr.api.gpu.GPUCommandLayout.*;
import static net.gamatron.ujr.platform.ffm.Native.*;

/** CAPI_GPUDriver.h uses naturally aligned structures, unlike the packed C++ driver. */
final class Gpu implements AutoCloseable {
    private static final StructLayout BUFFER = MemoryLayout.structLayout(JAVA_INT, JAVA_INT, JAVA_INT,
            JAVA_BOOLEAN, JAVA_BOOLEAN, MemoryLayout.paddingLayout(2));
    private static final StructLayout VERTICES = MemoryLayout.structLayout(JAVA_INT, JAVA_INT, ADDRESS);
    private static final StructLayout INDICES = MemoryLayout.structLayout(JAVA_INT, MemoryLayout.paddingLayout(4), ADDRESS);
    private static final StructLayout MATRIX = MemoryLayout.structLayout(MemoryLayout.sequenceLayout(16, JAVA_FLOAT));
    private static final StructLayout TARGET = MemoryLayout.structLayout(JAVA_BOOLEAN, MemoryLayout.paddingLayout(3),
            MemoryLayout.sequenceLayout(6, JAVA_INT), MemoryLayout.sequenceLayout(4, JAVA_FLOAT), JAVA_INT);
    private static final MethodHandle GET_TARGET = bind("ulViewGetRenderTarget", TARGET, ADDRESS);
    private static final MethodHandle PROJECT = bind("ulApplyProjection", MATRIX, MATRIX, JAVA_FLOAT, JAVA_FLOAT, JAVA_BOOLEAN);
    private static final MethodHandle BITMAP_WIDTH = bind("ulBitmapGetWidth", JAVA_INT, ADDRESS);
    private static final MethodHandle BITMAP_HEIGHT = bind("ulBitmapGetHeight", JAVA_INT, ADDRESS);
    private static final MethodHandle BITMAP_STRIDE = bind("ulBitmapGetRowBytes", JAVA_INT, ADDRESS);
    private static final MethodHandle BITMAP_FORMAT = bind("ulBitmapGetFormat", JAVA_INT, ADDRESS);
    private static final MethodHandle BITMAP_EMPTY = bind("ulBitmapIsEmpty", JAVA_BOOLEAN, ADDRESS);
    private static final MethodHandle BITMAP_SIZE = bind("ulBitmapGetSize", JAVA_LONG, ADDRESS);
    private static final MethodHandle LOCK = bind("ulBitmapLockPixels", ADDRESS, ADDRESS);
    private static final MethodHandle UNLOCK = bind("ulBitmapUnlockPixels", null, ADDRESS);
    private static final int C_COMMAND_SIZE = 844;
    private final UltralightGPUDriver driver;
    private int textureId, bufferId, geometryId;
    private Arena storage;
    private MemorySegment packed = NULL;
    private SegmentAllocator projection;
    private boolean submitting;

    Gpu(UltralightGPUDriver driver) { this.driver = driver; }

    static UltralightRenderTarget target(MemorySegment view) {
        try (var arena = Scratch.acquire()) {
            var data = (MemorySegment) GET_TARGET.invokeExact((SegmentAllocator) arena, view);
            var bytes = new byte[42];
            bytes[0] = data.get(JAVA_BYTE, 0);
            MemorySegment.copy(data, JAVA_BYTE, 4, bytes, 1, 20);
            bytes[21] = (byte) data.get(JAVA_INT, 24);
            MemorySegment.copy(data, JAVA_BYTE, 28, bytes, 22, 20);
            return new UltralightRenderTarget(bytes);
        } catch (Throwable t) { throw failure(t); }
    }

    void install(Callbacks c) {
        Callbacks.install("ulPlatformSetGPUDriver",
                c.gpuStub((_, _, _, _) -> driver.beginSynchronize()),
                c.gpuStub((_, _, _, _) -> driver.endSynchronize()),
                c.gpuId(() -> ++textureId),
                c.gpuStub(this::texture, JAVA_INT, ADDRESS, JAVA_INT),
                c.gpuStub(this::texture, JAVA_INT, ADDRESS, Surface.RECT),
                c.gpuStub((id, _, _, _) -> driver.destroyTexture(id), JAVA_INT),
                c.gpuId(() -> ++bufferId),
                c.gpuStub((id, b, _, _) -> driver.createRenderBuffer(id, b.get(JAVA_INT, 0),
                        b.get(JAVA_INT, 4), b.get(JAVA_INT, 8)), JAVA_INT, BUFFER),
                c.gpuStub((id, _, _, _) -> driver.destroyRenderBuffer(id), JAVA_INT),
                c.gpuId(() -> ++geometryId),
                c.gpuStub((id, v, i, _) -> geometry(id, v, i, true), JAVA_INT, VERTICES, INDICES),
                c.gpuStub((id, v, i, _) -> geometry(id, v, i, false), JAVA_INT, VERTICES, INDICES),
                c.gpuStub((id, _, _, _) -> driver.destroyGeometry(id), JAVA_INT),
                c.gpuStub((_, list, _, _) -> commands(list), INDICES),
                NULL);
    }

    private static ByteBuffer borrowed(Arena scope, MemorySegment data, long bytes) {
        return data.reinterpret(bytes, scope, null).asByteBuffer().order(ByteOrder.nativeOrder());
    }

    private void texture(int id, MemorySegment bitmap, MemorySegment dirty, int flags) throws Throwable {
        int w = (int) BITMAP_WIDTH.invokeExact(bitmap);
        int h = (int) BITMAP_HEIGHT.invokeExact(bitmap);
        int stride = (int) BITMAP_STRIDE.invokeExact(bitmap);
        int format = (int) BITMAP_FORMAT.invokeExact(bitmap);
        boolean empty = (boolean) BITMAP_EMPTY.invokeExact(bitmap);
        var data = empty ? null : (MemorySegment) LOCK.invokeExact(bitmap);
        try (var scope = Arena.ofConfined()) {
            var pixels = empty ? null : borrowed(scope, data, (long) BITMAP_SIZE.invokeExact(bitmap));
            if (dirty == null) {
                driver.createTexture(id, w, h, stride, format, pixels, flags);
            } else {
                driver.updateTexture(id, w, h, stride, format, pixels, dirty.get(JAVA_INT, 0),
                        dirty.get(JAVA_INT, 4), dirty.get(JAVA_INT, 8), dirty.get(JAVA_INT, 12));
            }
        } finally {
            if (!empty) UNLOCK.invokeExact(bitmap);
        }
    }

    private void geometry(int id, MemorySegment v, MemorySegment i, boolean create) {
        try (var scope = Arena.ofConfined()) {
            var vertices = borrowed(scope, v.get(ADDRESS, 8), Integer.toUnsignedLong(v.get(JAVA_INT, 4)));
            var indices = borrowed(scope, i.get(ADDRESS, 8), Integer.toUnsignedLong(i.get(JAVA_INT, 0)));
            if (create) driver.createGeometry(id, v.get(JAVA_INT, 0), vertices, indices);
            else driver.updateGeometry(id, v.get(JAVA_INT, 0), vertices, indices);
        }
    }

    private void reserve(int bytes) {
        if (packed.byteSize() >= bytes) return;
        long capacity = Math.max(bytes, packed.byteSize() * 2);
        close();
        storage = Arena.ofConfined();
        projection = SegmentAllocator.prefixAllocator(storage.allocate(MATRIX));
        packed = storage.allocate(capacity);
    }

    @Override public void close() {
        if (storage != null) {
            storage.close();
            storage = null;
            packed = NULL;
            projection = null;
        }
    }

    private void commands(MemorySegment list) throws Throwable {
        int count = list.get(JAVA_INT, 0);
        if (count == 0) return;
        var source = list.get(ADDRESS, 8).reinterpret(Math.multiplyExact(count, C_COMMAND_SIZE));
        int bytes = Math.multiplyExact(count, SIZE);
        try (var scope = Arena.ofConfined()) {
            // A reentrant render must not resize or overwrite the outer callback's buffer.
            if (submitting) {
                var nested = scope.allocate(bytes);
                pack(source, count, nested, projection);
                driver.updateCommandList(nested.asByteBuffer().order(ByteOrder.nativeOrder()));
            } else {
                reserve(bytes);
                pack(source, count, packed, projection);
                submitting = true;
                try {
                    driver.updateCommandList(borrowed(scope, packed, bytes));
                } finally {
                    submitting = false;
                }
            }
        }
    }

    private static void pack(MemorySegment source, int count, MemorySegment out, SegmentAllocator matrix) throws Throwable {
        for (int i = 0; i < count; i++) {
            int src = i * C_COMMAND_SIZE;
            int dst = i * SIZE;
            byte type = source.get(JAVA_BYTE, src);
            out.set(JAVA_BYTE, dst + TYPE, type);
            if (type == 1) {
                MemorySegment.copy(source, src + 4, out, dst + WIDTH, TRANSFORM - WIDTH);
                var projected = (MemorySegment) PROJECT.invokeExact(matrix, source.asSlice(src + 12, 64),
                        (float) source.get(JAVA_INT, src + 4), (float) source.get(JAVA_INT, src + 8), true);
                MemorySegment.copy(projected, 0, out, dst + TRANSFORM, 64);
                MemorySegment.copy(source, src + 76, out, dst + TEXTURING, RENDER_BUFFER - TEXTURING);
            } else {
                MemorySegment.copy(source, src + 4, out, dst + WIDTH, RENDER_BUFFER - WIDTH);
            }
            MemorySegment.copy(source, src + 84, out, dst + RENDER_BUFFER, CLIPS - RENDER_BUFFER);
            MemorySegment.copy(source, src + 300, out, dst + CLIPS, SCISSOR_RECT - CLIPS);
            MemorySegment.copy(source, src + 816, out, dst + SCISSOR_RECT, SIZE - SCISSOR_RECT);
        }
    }
}
