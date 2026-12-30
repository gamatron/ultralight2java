package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.*;
import java.lang.invoke.*;
import java.util.concurrent.atomic.AtomicReference;
import net.gamatron.ujr.core.util.RendererCallbackScope;

import static java.lang.foreign.ValueLayout.*;
import static net.gamatron.ujr.platform.ffm.Native.*;

/** No Java exception may escape an upcall, even on an SDK worker thread. */
final class Callbacks implements AutoCloseable {
    private final Arena arena = Arena.ofShared();
    private final AtomicReference<Throwable> failure;

    Callbacks(AtomicReference<Throwable> failure) { this.failure = failure; }

    @FunctionalInterface interface Action { Object invoke(Object[] args) throws Throwable; }

    private Object dispatch(Action action, Object fallback, Object[] args) {
        try {
            RendererCallbackScope.enter();
            try {
                return action.invoke(args);
            } finally {
                RendererCallbackScope.leave();
            }
        } catch (Throwable t) {
            failure.compareAndSet(null, t);
            return fallback;
        }
    }

    MemorySegment stub(Action action, MemoryLayout result, MemoryLayout... params) {
        var descriptor = result == null ? FunctionDescriptor.ofVoid(params) : FunctionDescriptor.of(result, params);
        Object fallback = result == ADDRESS ? NULL : result == JAVA_INT ? Integer.valueOf(0) : Boolean.FALSE;
        try {
            var dispatch = MethodHandles.lookup().findVirtual(Callbacks.class, "dispatch",
                    MethodType.methodType(Object.class, Action.class, Object.class, Object[].class));
            var target = dispatch.bindTo(this).bindTo(action).bindTo(fallback)
                    .asCollector(Object[].class, params.length).asType(descriptor.toMethodType());
            return LINKER.upcallStub(target, descriptor, arena);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    static void install(String function, MemorySegment... entries) {
        var layout = MemoryLayout.structLayout(java.util.Collections.nCopies(entries.length, ADDRESS)
                .toArray(MemoryLayout[]::new));
        try (var scope = Arena.ofConfined()) {
            var table = scope.allocate(layout);
            for (int i = 0; i < entries.length; i++) table.setAtIndex(ADDRESS, i, entries[i]);
            bind(function, null, layout).invokeExact(table);
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    static void clear(String function, int count) {
        var empty = new MemorySegment[count];
        java.util.Arrays.fill(empty, NULL);
        install(function, empty);
    }

    @Override public void close() { arena.close(); }
}
