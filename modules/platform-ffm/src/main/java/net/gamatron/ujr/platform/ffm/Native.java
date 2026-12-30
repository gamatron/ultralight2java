package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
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
        var function = FUNCTIONS.computeIfAbsent(name, key -> {
            var parameters = new MemoryLayout[args.length];
            for (int i = 0; i < args.length; i++) parameters[i] = layout(args[i]);
            return bind(key, result, parameters);
        });
        try {
            return function.invokeWithArguments(args);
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

    static MemorySegment cString(Arena arena, String text) {
        if (text.indexOf(0) >= 0) throw new IllegalArgumentException("Embedded NUL in C string");
        return arena.allocateFrom(text);
    }

    static MemorySegment string(Arena arena, String text) {
        var utf8 = arena.allocateFrom(text);
        var value = ptr("ulCreateStringUTF8", utf8, utf8.byteSize() - 1);
        return value.reinterpret(0, arena, p -> run("ulDestroyString", p));
    }

    static String read(MemorySegment value) {
        if (value.address() == 0) return "";
        long length = size("ulStringGetLength", value);
        if (length == 0) return "";
        var data = ptr("ulStringGetData", value).reinterpret(length);
        return new String(data.toArray(JAVA_BYTE), StandardCharsets.UTF_8);
    }

    static String owned(MemorySegment value) {
        try {
            return read(value);
        } finally {
            if (value.address() != 0) run("ulDestroyString", value);
        }
    }
}
