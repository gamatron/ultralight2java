package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.*;
import net.gamatron.ujr.api.dom.DomColor;

import static java.lang.foreign.ValueLayout.*;
import static net.gamatron.ujr.platform.ffm.Native.*;

final class Colors {
    private static final StructLayout COLOR = MemoryLayout.structLayout(JAVA_FLOAT, JAVA_FLOAT, JAVA_FLOAT, JAVA_FLOAT,
            JAVA_BYTE, JAVA_BYTE, MemoryLayout.paddingLayout(2));

    private static MemorySegment pack(Arena scope, DomColor color) {
        var data = scope.allocate(COLOR);
        data.set(JAVA_FLOAT, 0, color.r());
        data.set(JAVA_FLOAT, 4, color.g());
        data.set(JAVA_FLOAT, 8, color.b());
        data.set(JAVA_FLOAT, 12, color.a());
        data.set(JAVA_BYTE, 16, (byte) color.space());
        data.set(JAVA_BYTE, 17, (byte) color.flags());
        return data;
    }

    static DomColor parse(String css) {
        try (var scope = Arena.ofConfined()) {
            var text = css == null ? NULL : cString(scope, css);
            var data = (MemorySegment) bind("ulColorParse", COLOR, ADDRESS).invoke(scope, text);
            return new DomColor(data.get(JAVA_FLOAT, 0), data.get(JAVA_FLOAT, 4),
                    data.get(JAVA_FLOAT, 8), data.get(JAVA_FLOAT, 12),
                    Byte.toUnsignedInt(data.get(JAVA_BYTE, 16)), Byte.toUnsignedInt(data.get(JAVA_BYTE, 17)));
        } catch (Throwable t) { throw failure(t); }
    }

    static String hex(DomColor color) {
        try (var scope = Arena.ofConfined()) {
            return owned((MemorySegment) bind("ulColorToHexString", ADDRESS, COLOR).invokeExact(pack(scope, color)));
        } catch (Throwable t) { throw failure(t); }
    }

    static void background(MemorySegment config, String css) {
        var color = parse(css);
        if (!color.isSet()) throw new IllegalArgumentException("Invalid backgroundColor");
        try (var scope = Arena.ofConfined()) {
            bind("ulViewConfigSetBackgroundColor", null, ADDRESS, COLOR).invokeExact(config, pack(scope, color));
        } catch (Throwable t) { throw failure(t); }
    }

    static boolean style(MemorySegment element, Object property, DomColor color, boolean important) {
        try (var scope = Arena.ofConfined()) {
            if (property instanceof String name) {
                var set = bind("ulDOMElementSetStylePropertyColor", JAVA_BOOLEAN, ADDRESS, ADDRESS, COLOR, JAVA_BOOLEAN);
                return (boolean) set.invokeExact(element, cString(scope, name), pack(scope, color), important);
            }
            var set = bind("ulDOMElementSetStylePropertyColorByID", JAVA_BOOLEAN, ADDRESS, JAVA_INT, COLOR, JAVA_BOOLEAN);
            return (boolean) set.invokeExact(element, (int) property, pack(scope, color), important);
        } catch (Throwable t) { throw failure(t); }
    }
}
