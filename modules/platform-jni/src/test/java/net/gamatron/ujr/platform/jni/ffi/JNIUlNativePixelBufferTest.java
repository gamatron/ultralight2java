package net.gamatron.ujr.platform.jni.ffi;

import net.gamatron.ujr.core.UltralightJava;
import net.gamatron.ujr.core.platform.PlatformEnvironment;
import net.gamatron.ujr.core.platform.provider.PlatformEnvironmentProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JNIUlNativePixelBufferTest {
    private UltralightJava environment;

    @BeforeEach
    void activateEnvironment() {
        environment = new UltralightJava(PlatformEnvironment.loadWith(new NoOpProvider()));
        environment.activate();
    }

    @AfterEach
    void closeEnvironment() {
        environment.close();
    }

    @Test
    void closeIsIdempotentAndPreventsFurtherAccess() {
        CountingHolder holder = new CountingHolder();
        JNIUlNativePixelBuffer buffer = new JNIUlNativePixelBuffer(holder, new byte[16]);

        buffer.close();
        buffer.close();

        assertEquals(1, holder.unlockCount);
        assertThrows(IllegalStateException.class, buffer::asByteBuffer);
    }

    @Test
    void closeOnAnotherThreadDoesNotUnlock() throws InterruptedException {
        CountingHolder holder = new CountingHolder();
        JNIUlNativePixelBuffer buffer = new JNIUlNativePixelBuffer(holder, new byte[16]);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread thread = new Thread(() -> {
            try {
                buffer.close();
            } catch (Throwable throwable) {
                failure.set(throwable);
            }
        });

        thread.start();
        thread.join();

        assertEquals(IllegalStateException.class, failure.get().getClass());
        assertEquals(0, holder.unlockCount);
        buffer.close();
        assertEquals(1, holder.unlockCount);
    }

    @Test
    void environmentCanBeReactivatedOnSameThreadAfterClose() {
        environment.close();
        assertThrows(IllegalStateException.class, UltralightJava::getActiveInstance);

        environment = new UltralightJava(PlatformEnvironment.loadWith(new NoOpProvider()));
        environment.activate();
        assertEquals(environment, UltralightJava.getActiveInstance());
    }

    private static final class CountingHolder implements NativePixelBufferHolder {
        private int unlockCount;

        @Override
        public void unlockPixels(byte[] storage) {
            unlockCount++;
        }
    }

    private static final class NoOpProvider implements PlatformEnvironmentProvider {
        @Override public boolean supportsThisEnvironment() { return true; }
        @Override public void performLoading() { }
        @Override public <T> T tryProvideApi(Class<T> interfaceClass) { return null; }
        @Override public void cleanup() { }
    }
}
