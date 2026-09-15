package net.gamatron.ujr.example.glfw;
import net.gamatron.ujr.api.*;
import net.gamatron.ujr.api.gpu.UltralightGPUDriver;
import net.gamatron.ujr.core.UltralightJavaReborn;
import net.gamatron.ujr.core.platform.PlatformEnvironment;
import net.gamatron.ujr.example.glfw.bridge.FilesystemBridge;
import java.lang.reflect.Proxy;

/** Verifies Java callback failures return through JNI without unwinding through WebCore. */
public final class GPUFailureTest {
    public static void main(String[] args) throws Exception {
        final String expected = "intentional GPU texture failure";
        try (UltralightJavaReborn ujr = new UltralightJavaReborn(PlatformEnvironment.load())) {
            ujr.activate();
            UltralightPlatform platform = UltralightPlatform.instance();
            platform.usePlatformFontLoader(); platform.setFilesystem(new FilesystemBridge());
            platform.setConfig(new UltralightConfigBuilder().cachePath(System.getProperty("java.io.tmpdir") + "/ujr-failure-test")
                    .resourcePathPrefix(FilesystemBridge.RESOURCE_PREFIX).build());
            UltralightGPUDriver failing = (UltralightGPUDriver) Proxy.newProxyInstance(
                    GPUFailureTest.class.getClassLoader(), new Class<?>[]{UltralightGPUDriver.class},
                    (proxy, method, arguments) -> {
                        if (method.getName().equals("createTexture")) throw new IllegalStateException(expected);
                        return null;
                    });
            platform.setGPUDriver(failing);
            UltralightRenderer renderer = UltralightRenderer.getOrCreate();
            boolean lateRegistrationRejected = false;
            try { platform.setGPUDriver(null); } catch (RuntimeException e) { lateRegistrationRejected = e.getMessage().contains("before creating"); }
            if (!lateRegistrationRejected) throw new AssertionError("Late GPU driver replacement was accepted");
            UltralightView view = renderer.createView(64,64,new UltralightViewConfigBuilder().accelerated(true).build());
            view.loadHTML("<body style='background:red'>GPU failure test</body>");
            boolean caught = false;
            long deadline = System.nanoTime() + 5_000_000_000L;
            while(System.nanoTime() < deadline) {
                renderer.update(); renderer.refreshDisplay(0);
                try { renderer.render(); }
                catch (IllegalStateException e) {
                    if (!expected.equals(e.getMessage())) throw e;
                    caught = true; break;
                }
                Thread.sleep(5);
            }
            if (!caught) throw new AssertionError("GPU callback exception was not propagated");
        }
        System.out.println("GPU FAILURE TEST PASS: callback exception preserved, late replacement rejected, cleanup completed");
    }
}
