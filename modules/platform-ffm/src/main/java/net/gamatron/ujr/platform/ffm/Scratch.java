package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;

/**
 * Temporary input and output slots for synchronous downcalls. No allocation may escape the call.
 * Each nested call (for example during an SDK callback) gets a separate frame. The block and a bounded
 * text buffer are retained per thread and depth. Oversized requests are freed on close.
 */
final class Scratch implements SegmentAllocator, AutoCloseable {
    private static final ThreadLocal<Scratch> LOCAL = ThreadLocal.withInitial(Scratch::new);
    private final MemorySegment block = Arena.ofAuto().allocate(1024, 8);
    // A downcall uses at most one of size_t*, ULJSValue* or ULDOMError*.
    private final MemorySegment status = Arena.ofAuto().allocate(16, 8);
    private MemorySegment text;
    private Scratch nested;
    private Arena overflow;
    private long position;
    private boolean active;

    static Scratch acquire() {
        var frame = LOCAL.get();
        while (frame.active) {
            if (frame.nested == null) frame.nested = new Scratch();
            frame = frame.nested;
        }
        frame.active = true;
        return frame;
    }

    MemorySegment status() {
        return status.fill((byte) 0);
    }

    // Keep repeated medium-sized reads cheap without retaining arbitrary page content sizes.
    MemorySegment textBuffer(int minimum) {
        if (minimum > 16384) return allocate(minimum, 1);
        if (text == null || text.byteSize() < minimum) {
            int capacity = Math.max(256, Integer.highestOneBit(minimum - 1) << 1);
            text = Arena.ofAuto().allocate(capacity);
        }
        return text;
    }

    @Override public MemorySegment allocate(long bytes, long alignment) {
        long offset = (position + alignment - 1) & -alignment;
        if (alignment <= 8 && bytes <= block.byteSize() - offset) {
            var slot = block.asSlice(offset, bytes, alignment);
            position = offset + bytes;
            // SDK error structures and exception pointers rely on zero-initialized memory.
            return slot.fill((byte) 0);
        }
        if (overflow == null) overflow = Arena.ofConfined();
        return overflow.allocate(bytes, alignment);
    }

    @Override public void close() {
        if (overflow != null) {
            overflow.close();
            overflow = null;
        }
        position = 0;
        active = false;
    }
}
