package net.gamatron.ujr.api.dom;

import java.lang.ref.Cleaner;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongConsumer;

/** An SDK handle. Page DOM operations use the acquiring renderer thread; thread-safe
 * data contexts/bindings and immutable schemas have broader threading rules.
 * The SDK permits deferred destruction on the cleaner thread. Handles do not retain a page.
 */
public abstract class DomObject implements AutoCloseable {
    private static final Cleaner CLEANER = Cleaner.create();
    private final Thread owner = Thread.currentThread();
    private final State state;
    private final Cleaner.Cleanable cleanable;

    private static final class State implements Runnable {
        final AtomicLong handle;
        final LongConsumer destroy;
        State(long handle, LongConsumer destroy) { this.handle = new AtomicLong(handle); this.destroy = destroy; }
        @Override public void run() { long value = handle.getAndSet(0); if (value != 0) destroy.accept(value); }
    }

    protected DomObject(long handle, LongConsumer destroy) {
        if (handle == 0) throw new IllegalArgumentException("Null DOM handle");
        state = new State(handle, destroy);
        cleanable = CLEANER.register(this, state);
    }

    protected static long checkedHandle(DomObject object) {
        if (object == null) return 0;
        object.checkThread();
        object.checkScope();
        long handle = object.state.handle.get();
        if (handle == 0) throw new IllegalStateException("DOM handle is closed");
        return handle;
    }

    private void checkThread() {
        if (requiresOwnerThread() && Thread.currentThread() != owner) throw new IllegalStateException("DOM operation requires its renderer thread");
    }

    protected boolean requiresOwnerThread() { return true; }
    protected boolean permitsCloseFromAnyThread() { return false; }
    /** For SDK entry points explicitly permitting any thread. Hold operationLock()
     * until the native operation finishes, so close cannot invalidate the handle.
     */
    protected final long checkedHandleForAnyThreadOperation() {
        checkScope();
        long handle = state.handle.get();
        if (handle == 0) throw new IllegalStateException("DOM handle is closed");
        return handle;
    }
    protected Object operationLock() { return this; }
    protected void checkScope() {}

    public final boolean isClosed() { return state.handle.get() == 0; }
    @Override public final void close() { synchronized (operationLock()) { if (!permitsCloseFromAnyThread()) checkThread(); cleanable.clean(); } }
}
