package net.gamatron.ujr.api.profiler;
/** Pro SDK profiler. All callbacks can run concurrently on native SDK threads.
 * Maintain scope stacks per thread. Do not re-enter rendering/lifecycle APIs.
 * Frame/event IDs are unsigned 64-bit bit patterns stored in Java longs. */
public interface UltralightProfiler {
    void beginScope(String name);
    void endScope();
    default void beginFrame(long frameId) {}
    default void endFrame() {}
    void emitEvent(String name, String detail);
    void emitCounter(String name, long value);
    /** Nonzero event ID; zero means no event. Detail may be null. */
    long beginEvent(String name, String detail);
    void endEvent(long id);
}
