package net.gamatron.ujr.platform.jni.ffi;

import net.gamatron.ujr.api.util.UltralightBuffer;

import java.nio.ByteBuffer;
import java.lang.ref.Cleaner;
import java.util.concurrent.atomic.AtomicBoolean;
import net.gamatron.ujr.core.UltralightJava;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;

public class JNIUlNativePixelBuffer implements UltralightBuffer {
    private static final Cleaner CLEANER = Cleaner.create();
    private final ByteBuffer buffer;
    private final Cleanup cleanup;
    private final Cleaner.Cleanable cleanable;

    public JNIUlNativePixelBuffer(NativePixelBufferHolder holder, Object storage) {
        if (storage instanceof ByteBuffer) {
            // Got a direct buffer
            buffer = (ByteBuffer) storage;
            cleanup = new Cleanup(holder, null);
        } else {
            // Got a byte array, we need to store both
            buffer = ByteBuffer.wrap((byte[]) storage);
            cleanup = new Cleanup(holder, (byte[]) storage);
        }
        cleanable = CLEANER.register(this, cleanup);
    }

    @Override
    public ByteBuffer asByteBuffer() {
        if (cleanup.closed.get()) throw new IllegalStateException("The pixel buffer has already been unlocked");
        return buffer;
    }

    @Override
    public void close() {
        // Unlock the pixels when closing the buffer.
        //
        // Passing null as the array here is fine, as this signals to the native
        // code that no writeback is necessary.
        if (cleanup.closed.get()) return;
        UltralightJava.getActiveInstance().validateThread();
        if (cleanup.owner != Thread.currentThread()) {
            throw new IllegalStateException("Pixel buffer must be closed on its owner thread");
        }
        cleanup.releaseNow();
        cleanable.clean();
    }

    private static final class Cleanup implements Runnable {
        private final NativePixelBufferHolder holder;
        private final byte[] array;
        private final Thread owner = Thread.currentThread();
        private final AtomicBoolean closed = new AtomicBoolean();

        private Cleanup(NativePixelBufferHolder holder, byte[] array) {
            this.holder = holder;
            this.array = array;
        }

        private void releaseNow() {
            if (!closed.compareAndSet(false, true)) return;
            try {
                holder.unlockPixels(array);
            } catch (RuntimeException | Error failure) {
                closed.set(false);
                throw failure;
            }
        }

        @Override
        public void run() {
            if (!closed.compareAndSet(false, true)) return;
            ObjectCollector.enqueueJavaCleanup(owner, () -> holder.unlockPixels(array));
        }
    }
}
