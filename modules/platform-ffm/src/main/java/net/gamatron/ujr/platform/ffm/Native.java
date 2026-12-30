package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodType;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;

import static java.lang.foreign.ValueLayout.*;

/** SDK 2.0.0-beta.2, 64-bit ABI. Libraries stay loaded for deferred DomObject destruction. */
final class Native {
    static final Linker LINKER = Linker.nativeLinker();
    static final MemorySegment NULL = MemorySegment.NULL;
    private static final ConcurrentHashMap<String, MethodHandle> FUNCTIONS = new ConcurrentHashMap<>();

    static MethodHandle bind(String name, MemoryLayout result, MemoryLayout... args) {
        var symbol = SymbolLookup.loaderLookup().findOrThrow(name);
        return LINKER.downcallHandle(symbol, result == null
                ? FunctionDescriptor.ofVoid(args) : FunctionDescriptor.of(result, args));
    }

    private static MemoryLayout layout(Object argument) {
        return switch (argument) {
            case MemorySegment _ -> ADDRESS;
            case Integer _ -> JAVA_INT;
            case Long _ -> JAVA_LONG;
            case Boolean _ -> JAVA_BOOLEAN;
            case Double _ -> JAVA_DOUBLE;
            case Float _ -> JAVA_FLOAT;
            default -> throw new IllegalArgumentException("Invalid C argument " + argument.getClass());
        };
    }

    // Only scalar parameters here. Struct arguments and hot paths use explicit descriptors.
    static Object call(String name, MemoryLayout result, Object... args) {
        var function = FUNCTIONS.get(name);
        if (function == null) {
            function = FUNCTIONS.computeIfAbsent(name, key -> {
                var parameters = new MemoryLayout[args.length];
                for (int i = 0; i < args.length; i++) parameters[i] = layout(args[i]);
                return bind(key, result, parameters).asSpreader(Object[].class, args.length)
                        .asType(MethodType.methodType(Object.class, Object[].class));
            });
        }
        try {
            return function.invokeExact(args);
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    static RuntimeException failure(Throwable t) {
        if (t instanceof Error e) throw e;
        return t instanceof RuntimeException e ? e : new IllegalStateException(t);
    }

    static MemorySegment ptr(String name, Object... args) { return (MemorySegment) call(name, ADDRESS, args); }
    static void run(String name, Object... args) { call(name, null, args); }
    static boolean bool(String name, Object... args) { return (boolean) call(name, JAVA_BOOLEAN, args); }
    static int integer(String name, Object... args) { return (int) call(name, JAVA_INT, args); }
    static long size(String name, Object... args) { return (long) call(name, JAVA_LONG, args); }
    static double number(String name, Object... args) { return (double) call(name, JAVA_DOUBLE, args); }

    private static final MemorySegment CLASS = Arena.global().allocateFrom("class");
    private static final MemorySegment STYLE = Arena.global().allocateFrom("style");
    private static final MemorySegment ID = Arena.global().allocateFrom("id");

    static MemorySegment cString(SegmentAllocator arena, String text) {
        return switch (text) {
            case "class" -> CLASS;
            case "style" -> STYLE;
            case "id" -> ID;
            default -> {
                if (text.indexOf(0) >= 0) throw new IllegalArgumentException("Embedded NUL in C string");
                yield arena.allocateFrom(text);
            }
        };
    }

    // Bind only after the SDK libraries have been loaded.
    private static final class Strings {
        static final MethodHandle CREATE = bind("ulCreateStringUTF8", ADDRESS, ADDRESS, JAVA_LONG);
        static final MethodHandle LENGTH = bind("ulStringGetLength", JAVA_LONG, ADDRESS);
        static final MethodHandle DATA = bind("ulStringGetData", ADDRESS, ADDRESS);
        static final MethodHandle DESTROY = bind("ulDestroyString", null, ADDRESS);
        static final ThreadLocal<byte[]> BYTES = ThreadLocal.withInitial(() -> new byte[1024]);
    }

    static MemorySegment string(Arena arena, String text) {
        var utf8 = arena.allocateFrom(text);
        try {
            var value = (MemorySegment) Strings.CREATE.invokeExact(utf8, utf8.byteSize() - 1);
            return value.reinterpret(0, arena, Native::destroyString);
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    static void destroyString(MemorySegment value) {
        try {
            Strings.DESTROY.invokeExact(value);
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    static String decode(MemorySegment data, int length) {
        if (length == 0) return "";
        byte[] bytes = Strings.BYTES.get();
        if (length > bytes.length) bytes = new byte[length];
        MemorySegment.copy(data, JAVA_BYTE, 0, bytes, 0, length);
        return new String(bytes, 0, length, StandardCharsets.UTF_8);
    }

    static String read(MemorySegment value) {
        if (value.address() == 0) return "";
        try {
            long length = (long) Strings.LENGTH.invokeExact(value);
            if (length == 0) return "";
            var data = (MemorySegment) Strings.DATA.invokeExact(value);
            return decode(data.reinterpret(length), Math.toIntExact(length));
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    static String owned(MemorySegment value) {
        try {
            return read(value);
        } finally {
            if (value.address() != 0) destroyString(value);
        }
    }
}
