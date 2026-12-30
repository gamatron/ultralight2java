package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.lang.ref.Reference;
import java.nio.charset.StandardCharsets;

import static java.lang.foreign.ValueLayout.*;
import static net.gamatron.ujr.platform.ffm.Native.*;

/** The SDK reports success separately from byte count. A successful zero-byte read is present. */
final class Attributes {
    private static final MemorySegment CLASS = Arena.global().allocateFrom("class");
    private static final MemorySegment STYLE = Arena.global().allocateFrom("style");
    private static final MemorySegment ID = Arena.global().allocateFrom("id");
    private static final MethodHandle GET = bind("ulDOMElementGetAttributeUTF8", JAVA_BOOLEAN,
            ADDRESS, ADDRESS, ADDRESS, JAVA_LONG, ADDRESS);
    private static final MethodHandle TEXT = bind("ulDOMElementGetTextContentUTF8", JAVA_BOOLEAN,
            ADDRESS, ADDRESS, JAVA_LONG, ADDRESS);
    private static final ThreadLocal<Attributes> LOCAL = ThreadLocal.withInitial(Attributes::new);
    private final MemorySegment length = Arena.ofAuto().allocate(JAVA_LONG);
    private final MemorySegment scratch = Arena.ofAuto().allocate(256);

    static String get(FfmDomElement element, String name) {
        byte[] bytes = attribute(element, name);
        return bytes == null ? null : new String(bytes, StandardCharsets.UTF_8);
    }

    static byte[] attribute(FfmDomElement element, String name) {
        var key = switch (name) {
            case "class" -> CLASS;
            case "style" -> STYLE;
            case "id" -> ID;
            default -> null;
        };
        if (key != null) return LOCAL.get().copy(element, key);
        try (var arena = Arena.ofConfined()) {
            return LOCAL.get().copy(element, cString(arena, name));
        }
    }

    static byte[] text(FfmDomElement element) { return LOCAL.get().copy(element, null); }

    private byte[] copy(FfmDomElement element, MemorySegment key) {
        var handle = element.handle();
        var buffer = scratch;
        try {
            for (int i = 0; i < 8; i++) {
                length.set(JAVA_LONG, 0, 0);
                boolean ok = key == null
                        ? (boolean) TEXT.invokeExact(handle, buffer, buffer.byteSize(), length)
                        : (boolean) GET.invokeExact(handle, key, buffer, buffer.byteSize(), length);
                int count = Math.toIntExact(length.get(JAVA_LONG, 0));
                if (count <= buffer.byteSize()) return ok ? buffer.asSlice(0, count).toArray(JAVA_BYTE) : null;
                buffer = Arena.ofAuto().allocate(count);
            }
            throw new IllegalStateException("DOM text did not stabilize");
        } catch (Throwable t) {
            throw failure(t);
        } finally {
            Reference.reachabilityFence(element);
        }
    }
}
