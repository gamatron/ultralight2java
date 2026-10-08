package net.gamatron.ujr.api.thread;
/** SDK native-thread factory. May be called concurrently on SDK threads.
 * Call request.startNativeThread to create a joinable SDK-owned thread.
 * Returning without starting reports failure; do not re-enter SDK lifecycle operations. */
@FunctionalInterface public interface UltralightThreadFactory {
    void createThread(UlThreadRequest request);
}
