package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandle;
import java.lang.ref.Reference;

import static java.lang.foreign.ValueLayout.*;
import static net.gamatron.ujr.platform.ffm.Native.*;

/** The SDK reports success separately from byte count. A successful zero-byte read is present. */
final class Attributes {
    private static final MethodHandle GET = bind("ulDOMElementGetAttributeUTF8", JAVA_BOOLEAN,
            ADDRESS, ADDRESS, ADDRESS, JAVA_LONG, ADDRESS);
    private static final MethodHandle TEXT = bind("ulDOMElementGetTextContentUTF8", JAVA_BOOLEAN,
            ADDRESS, ADDRESS, JAVA_LONG, ADDRESS);

    private interface Decoder<T> {
        T decode(MemorySegment data, int count);
    }

    private static byte[] copy(MemorySegment data, int count) {
        byte[] bytes = new byte[count];
        MemorySegment.copy(data, JAVA_BYTE, 0, bytes, 0, count);
        return bytes;
    }

    static String get(FfmDomElement element, String name) {
        try (var scratch = Scratch.acquire()) {
            return read(scratch, element, cString(scratch, name), Native::decode);
        }
    }

    static byte[] attribute(FfmDomElement element, String name) {
        try (var scratch = Scratch.acquire()) {
            return read(scratch, element, cString(scratch, name), Attributes::copy);
        }
    }

    static byte[] text(FfmDomElement element) {
        try (var scratch = Scratch.acquire()) {
            return read(scratch, element, null, Attributes::copy);
        }
    }

    private static <T> T read(Scratch scratch, FfmDomElement element, MemorySegment key, Decoder<T> decoder) {
        var handle = element.handle();
        var length = scratch.status();
        var buffer = scratch.textBuffer(256);
        try {
            for (int i = 0; i < 8; i++) {
                if (i > 0) length.set(JAVA_LONG, 0, 0);
                boolean ok = key == null
                        ? (boolean) TEXT.invokeExact(handle, buffer, buffer.byteSize(), length)
                        : (boolean) GET.invokeExact(handle, key, buffer, buffer.byteSize(), length);
                int count = Math.toIntExact(length.get(JAVA_LONG, 0));
                if (count <= buffer.byteSize()) return ok ? decoder.decode(buffer, count) : null;
                buffer = scratch.textBuffer(count);
            }
            throw new IllegalStateException("DOM text did not stabilize");
        } catch (Throwable t) {
            throw failure(t);
        } finally {
            Reference.reachabilityFence(element);
        }
    }
}
