package net.gamatron.ujr.platform.jni.gc;

/** Internal contract implemented by Java wrappers which own a native collector. */
public interface NativeResource extends AutoCloseable {
    /** Validates thread affinity and drains forgotten resources before entering JNI. */
    default void validateNativeResource() {
        ObjectCollector.validateOwner(nativeCollectorHandle());
        ObjectCollector.enterNativeBoundary();
        if (isNativeResourceClosed()) {
            throw new IllegalStateException("Native resource is closed");
        }
    }

    /** Invalidates the Java-side handles without releasing native state. */
    void invalidateNativeResource();

    /** Returns whether this wrapper has already been closed or invalidated. */
    boolean isNativeResourceClosed();

    /** Opaque collector identity used to enforce owner-thread affinity. */
    long nativeCollectorHandle();

    /** Java callback delegates needed until native teardown has completed. */
    default Object retainForNativeCleanup() { return null; }

    @Override
    void close();
}
