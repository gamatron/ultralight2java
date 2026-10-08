package net.gamatron.ujr.core;

import net.gamatron.ujr.core.platform.PlatformEnvironment;
import net.gamatron.ujr.api.UltralightPlatform;
import net.gamatron.ujr.api.UltralightRenderer;

/**
 * Main entry point for the Ultralight Java library.
 */
public class UltralightJava implements AutoCloseable {
    private static final ThreadLocal<UltralightJava> THREAD_INSTANCE = new ThreadLocal<>();

    private final PlatformEnvironment platformEnvironment;

    private Thread boundThread;
    private boolean closed;

    /**
     * Retrieves the active Ultralight Java instance for the current thread.
     * <p>
     * This may only be called after {@link #activate()} has been called on the current thread.
     *
     * @return the active Ultralight Java instance
     * @throws IllegalStateException if no Ultralight Java instance is active on this thread
     */
    public static UltralightJava getActiveInstance() {
        UltralightJava instance = THREAD_INSTANCE.get();

        if (instance == null || instance.closed) {
            throw new IllegalStateException("No Ultralight Java instance is active on this thread");
        }

        return instance;
    }

    /**
     * Creates a new Ultralight Java instance.
     * <p>
     * While Java technically allows you to call this multiple times, doing so is not recommended at
     * the moment. This may change in the future.
     *
     * @param platformEnvironment the platform environment to use
     */
    public UltralightJava(PlatformEnvironment platformEnvironment) {
        this.platformEnvironment = platformEnvironment;
    }

    /**
     * Performs cleanup of the library.
     * <p>
     * This should be called after you are done using the library.
     */
    public void cleanup() {
        close();
    }

    /**
     * Activates the current thread as the Ultralight Java thread.
     * <p>
     * All Ultralight Java objects must be created on the Ultralight Java thread and used
     * there. This method should be called before creating any Ultralight Java objects.
     *
     * @throws IllegalStateException if another Ultralight Java instance is already active on this thread or
     *                               if this Ultralight Java instance is already bound to a thread
     */
    public void activate() {
        if (closed) throw new IllegalStateException("This Ultralight environment is closed");
        if (THREAD_INSTANCE.get() != null) {
            throw new IllegalStateException("Another Ultralight Java instance is already active on this thread");
        } else if (this.boundThread != null) {
            throw new IllegalStateException("This Ultralight Java instance is already bound to a thread");
        }

        this.boundThread = Thread.currentThread();

        THREAD_INSTANCE.set(this);
    }

    /**
     * Determines whether the current thread is the Ultralight Java thread belonging to this instance.
     *
     * @return true if the current thread is the Ultralight Java thread belonging to this instance,
     * false otherwise
     */
    public boolean isOnCorrectThread() {
        return this.boundThread != null && this.boundThread.equals(Thread.currentThread());
    }

    /**
     * Validates that the current thread is the Ultralight Java thread belonging to this instance.
     *
     * @throws IllegalStateException if the current thread is not the Ultralight Java thread belonging to this
     *                               instance
     */
    public void validateThread() {
        if (closed) throw new IllegalStateException("This Ultralight environment is closed");
        if (!isOnCorrectThread()) {
            throw new IllegalStateException("This method must be called on the Ultralight Java thread");
        }
    }

    /**
     * Retrieves the platform environment backing this Ultralight Java instance.
     *
     * @return the platform environment backing this instance
     */
    public PlatformEnvironment getPlatformEnvironment() {
        return platformEnvironment;
    }

    @Override
    public void close() {
        net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy();
        if (closed) return;
        if (boundThread != null) validateThread();
        try { this.platformEnvironment.cleanup(); }
        finally {
            UltralightRenderer.clearThreadInstance();
            UltralightPlatform.clearThreadInstance();
            if (THREAD_INSTANCE.get() == this) THREAD_INSTANCE.remove();
            boundThread = null;
            closed = true;
        }
    }
}
