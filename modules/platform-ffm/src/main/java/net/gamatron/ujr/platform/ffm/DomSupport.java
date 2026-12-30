package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import net.gamatron.ujr.api.dom.*;

import static java.lang.foreign.ValueLayout.*;
import static net.gamatron.ujr.platform.ffm.Native.*;

final class DomSupport {
    private static final MemoryLayout RECT = MemoryLayout.structLayout(
            JAVA_DOUBLE, JAVA_DOUBLE, JAVA_DOUBLE, JAVA_DOUBLE);
    static final MethodHandle ELEMENT_RECT = bind("ulDOMElementGetBoundingClientRect", RECT, ADDRESS);
    static final MethodHandle RANGE_RECT = bind("ulDOMRangeGetBoundingClientRect", RECT, ADDRESS);
    private static final MethodHandle CLIENT_RECTS = bind("ulDOMRangeGetClientRects", JAVA_LONG, ADDRESS, ADDRESS, JAVA_LONG);
    private static final MethodHandle VALIDITY = bind("ulDOMElementGetValidity", JAVA_BOOLEAN, ADDRESS, ADDRESS);

    // ULDOMNodeOrString is a node pointer, UTF-8 data pointer and size_t length.
    static MemorySegment items(SegmentAllocator scope, DomItem[] items) {
        var entries = scope.allocate(24L * items.length, 8);
        for (int i = 0; i < items.length; i++) {
            var item = items[i];
            long offset = 24L * i;
            if (item.node() != null) {
                entries.set(ADDRESS, offset, ((FfmDomNode) item.node()).handle());
            } else {
                var text = scope.allocateFrom(item.text());
                entries.set(ADDRESS, offset + 8, text);
                entries.set(JAVA_LONG, offset + 16, text.byteSize() - 1);
            }
        }
        return entries;
    }

    static DomJSErrorDetails details(MemorySegment value) {
        try (var scope = Arena.ofConfined()) {
            var data = scope.allocate(40, 8);
            try {
                if (!bool("ulJSValueGetErrorDetails", value, data)) return null;
                return new DomJSErrorDetails(data.get(JAVA_INT, 0), read(data.get(ADDRESS, 8)),
                        read(data.get(ADDRESS, 16)), Integer.toUnsignedLong(data.get(JAVA_INT, 24)),
                        Integer.toUnsignedLong(data.get(JAVA_INT, 28)), read(data.get(ADDRESS, 32)));
            } finally {
                run("ulJSErrorDetailsRelease", data);
            }
        }
    }

    static DomJSException scriptError(MemorySegment exception) {
        try {
            var error = details(exception);
            if (error == null) return new DomJSException(0, "", "", 0, 0, "");
            return new DomJSException(error.type(), error.message(), error.sourceURL(),
                    error.line(), error.column(), error.scriptStack());
        } finally {
            run("ulDestroyJSValue", exception);
        }
    }

    static void check(MemorySegment error) {
        int code = error.get(JAVA_INT, 0);
        String message = owned(error.get(ADDRESS, 8));
        if (code != 0) throw new DomException(code, message);
    }

    private static DomRect unpack(MemorySegment data) {
        return new DomRect(data.get(JAVA_DOUBLE, 0), data.get(JAVA_DOUBLE, 8),
                data.get(JAVA_DOUBLE, 16), data.get(JAVA_DOUBLE, 24));
    }

    static DomRect rect(MethodHandle get, MemorySegment handle) {
        try (var arena = Scratch.acquire()) {
            return unpack((MemorySegment) get.invokeExact((SegmentAllocator) arena, handle));
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    static DomRect[] rects(MemorySegment range) {
        try (var arena = Scratch.acquire()) {
            long count = (long) CLIENT_RECTS.invokeExact(range, NULL, 0L);
            for (int i = 0; i < 8; i++) {
                long capacity = Math.toIntExact(count);
                var data = arena.allocate(capacity * 32, 8);
                count = (long) CLIENT_RECTS.invokeExact(range, data, capacity);
                if (count > capacity) continue;
                var result = new DomRect[(int) count];
                for (int j = 0; j < count; j++) result[j] = unpack(data.asSlice(j * 32L, 32));
                return result;
            }
            throw new IllegalStateException("DOM rectangles did not stabilize");
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    static DomValidity validity(MemorySegment handle) {
        try (var arena = Scratch.acquire()) {
            var data = arena.allocate(11);
            if (!(boolean) VALIDITY.invokeExact(handle, data)) return null;
            var b = data.toArray(JAVA_BYTE);
            return new DomValidity(b[0]!=0, b[1]!=0, b[2]!=0, b[3]!=0, b[4]!=0, b[5]!=0,
                    b[6]!=0, b[7]!=0, b[8]!=0, b[9]!=0, b[10]!=0);
        } catch (Throwable t) {
            throw failure(t);
        }
    }
}
