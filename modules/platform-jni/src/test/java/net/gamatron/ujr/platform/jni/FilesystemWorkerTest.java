package net.gamatron.ujr.platform.jni;

import net.gamatron.ujr.api.*;
import net.gamatron.ujr.api.filesystem.UltralightFilesystem;
import net.gamatron.ujr.api.util.NioUltralightBuffer;
import net.gamatron.ujr.api.util.UltralightBuffer;
import net.gamatron.ujr.core.UltralightJava;
import net.gamatron.ujr.core.platform.PlatformEnvironment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class FilesystemWorkerTest {
    @TempDir Path cache;

    @Test
    void externalStylesheetRunsOnWorkerAndFailuresReachJava() throws Exception {
        Thread owner = Thread.currentThread();
        AtomicReference<Thread> worker = new AtomicReference<>();
        java.util.concurrent.atomic.AtomicInteger fontLoads = new java.util.concurrent.atomic.AtomicInteger();
        AtomicReference<Thread> failingWorker = new AtomicReference<>();
        java.util.concurrent.atomic.AtomicBoolean releaseLoaded = new java.util.concurrent.atomic.AtomicBoolean();
        IllegalStateException fontFailure = new IllegalStateException("font loader failure");
        IllegalStateException releaseFailure = new IllegalStateException("buffer release failure");
        IllegalStateException expected = new IllegalStateException("filesystem worker failure");
        UltralightFilesystem filesystem = new UltralightFilesystem() {
            @Override public boolean fileExists(String path) {
                if (path.endsWith("broken.css")) return true;
                return (path.endsWith("fixture.css") || path.endsWith("release.css")) || path.startsWith("resources/");
            }
            @Override public String getFileMimeType(String path) { return "text/css"; }
            @Override public String getFileCharset(String path) { return "utf-8"; }
            @Override public UltralightBuffer openFile(String path) throws IOException {
                // SDK platforms may open a resource without first checking FileExists.
                // Exercise the actual worker operation rather than assuming callback ordering.
                if (path.endsWith("broken.css")) {
                    failingWorker.set(Thread.currentThread());
                    throw expected;
                }
                byte[] bytes;
                if ((path.endsWith("fixture.css") || path.endsWith("release.css"))) {
                    worker.set(Thread.currentThread());
                    if (path.endsWith("release.css")) releaseLoaded.set(true);
                    bytes = "html, body { background: rgb(220, 230, 240); } body { color: rgb(12, 34, 56); }".getBytes(StandardCharsets.UTF_8);
                } else {
                    var resource = UltralightResources.getResource(path.substring("resources/".length()));
                    if (resource == null) throw new IOException(path);
                    try (var stream = resource.toURL().openStream()) { bytes = stream.readAllBytes(); }
                }
                // A heap buffer is copied by JNI and released synchronously, independent of SDK caches.
                ByteBuffer buffer = path.endsWith("release.css") ? ByteBuffer.wrap(bytes)
                    : ByteBuffer.allocateDirect(bytes.length).put(bytes).flip();
                return new NioUltralightBuffer(buffer) {
                    @Override public void close() { if (path.endsWith("release.css")) throw releaseFailure; }
                };
            }
        };
        try (var runtime = new UltralightJava(PlatformEnvironment.load())) {
            runtime.activate();
            var platform = UltralightPlatform.instance();
            platform.setFilesystem(filesystem);
            var fontPath = java.util.stream.Stream.of("C:/Windows/Fonts/cambria.ttc", "C:/Windows/Fonts/arial.ttf",
                "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", "/System/Library/Fonts/Supplemental/Arial.ttf")
                .map(Path::of).filter(java.nio.file.Files::isRegularFile).findFirst().orElseThrow();
            var fontSource = net.gamatron.ujr.api.font.UltralightFontSource.fromBuffer(ByteBuffer.wrap(java.nio.file.Files.readAllBytes(fontPath)), fontPath.toString().endsWith(".ttc") ? 1 : 0);
            var fontLoader = new net.gamatron.ujr.api.font.UltralightFontLoader() {
                @Override public String fallbackFont() { return "BindingFont"; }
                @Override public String fallbackFontForCharacters(String text, int weight, boolean italic) { return "BindingFont"; }
                @Override public net.gamatron.ujr.api.font.UltralightFontSource load(String family, int weight, boolean italic) {
                    fontLoads.incrementAndGet();
                    if (family.equals("BindingFailure")) throw fontFailure;
                    assertThrows(IllegalStateException.class, runtime::close, "Font callbacks protect renderer lifetime");
                    return fontSource;
                }
            };
            platform.setFontLoader(fontLoader); assertSame(fontLoader, platform.fontLoader());
            platform.setConfig(new UltralightConfigBuilder().cachePath(cache.toString()).resourcePathPrefix("resources/").build());
            var renderer = UltralightRenderer.getOrCreate();
            var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().accelerated(false).build());
            view.loadHTML("<link rel='stylesheet' href='file:///fixture.css'><body>Worker text</body>", "file:///index.html");
            long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
            String color = "";
            while (System.nanoTime() < deadline && !color.equals("rgb(12, 34, 56)")) {
                renderer.update();
                renderer.render();
                color = view.evaluateScript("document.body ? getComputedStyle(document.body).color : ''");
                Thread.sleep(10);
            }
            assertEquals("rgb(12, 34, 56)", color, "External CSS must actually affect layout");
            var surface = assertInstanceOf(net.gamatron.ujr.api.bitmap.UltralightBitmapSurface.class,
                view.surface(), "Default SDK surface must be exposed as a bitmap surface");
            assertEquals(200, surface.width());
            assertEquals(100, surface.height());
            int background = 0;
            long paintDeadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
            do {
                renderer.update();
                renderer.refreshDisplay(view.displayId());
                renderer.render();
                try (var pixels = surface.lockPixels()) {
                    var data = pixels.asByteBuffer();
                    background = (data.get(3) & 255) << 24 | (data.get(2) & 255) << 16
                        | (data.get(1) & 255) << 8 | data.get(0) & 255;
                }
                if (background == 0xffdce6f0) break;
                Thread.sleep(10);
            } while (System.nanoTime() < paintDeadline);
            assertEquals(0xffdce6f0, background, "External CSS must paint the default SDK surface");
            int ink = 0;
            try (var pixels = surface.lockPixels()) {
                var data = pixels.asByteBuffer();
                for (int y=8; y<40; y++) for (int x=8; x<180; x++) {
                    int offset = Math.toIntExact(y*surface.rowBytes()+x*4);
                    if ((data.get(offset)&255)<180 && (data.get(offset+1)&255)<180 && (data.get(offset+2)&255)<180) ink++;
                }
            }
            assertTrue(ink>10, "Custom font bytes/face must actually render glyph ink");

            assertTrue(fontLoads.get() > 0, "Custom in-memory font must actually be loaded for the page");
            assertThrows(net.gamatron.ujr.platform.jni.exception.CPPException.class, platform::usePlatformFontLoader, "Cannot replace the font service after renderer creation");
            assertNotNull(worker.get());
            assertTrue(worker.get().isDaemon());
            assertNotSame(owner, worker.get(), "Exercise an SDK worker, not the Java owner thread");

            long loadedDeadline=System.nanoTime()+Duration.ofSeconds(10).toNanos();
            while(view.isLoading() && System.nanoTime()<loadedDeadline) { renderer.update(); Thread.sleep(10); }
            assertFalse(view.isLoading(),"First CSS page must finish before navigating");
            view.loadHTML("<link rel='stylesheet' href='file:///broken.css'><body>Failure</body>", "file:///failure.html");
            var actual = assertThrows(IllegalStateException.class, () -> {
                long end = System.nanoTime() + Duration.ofSeconds(10).toNanos();
                while (System.nanoTime() < end) { renderer.update(); Thread.sleep(10); }
            });
            assertSame(expected, actual, "Preserve the original Java exception across the worker boundary");
            assertNotNull(failingWorker.get()); assertNotSame(owner,failingWorker.get()); assertTrue(failingWorker.get().isDaemon());
            view.loadHTML("<link rel='stylesheet' href='file:///release.css'><body>Release</body>", "file:///index.html");
            var released = assertThrows(IllegalStateException.class, () -> {
                long end = System.nanoTime() + Duration.ofSeconds(10).toNanos();
                while (System.nanoTime() < end) { renderer.update(); Thread.sleep(10); }
            });
            assertTrue(releaseLoaded.get());
            assertSame(releaseFailure, released, "Buffer release errors must reach Java");
            var fontError = assertThrows(IllegalStateException.class, () -> {
                view.loadHTML("<body style='font-family:BindingFailure'>Font callback</body>", "file:///font-error.html");
                long end = System.nanoTime() + Duration.ofSeconds(10).toNanos();
                while (System.nanoTime() < end) { renderer.update(); renderer.render(); Thread.sleep(10); }
            });
            assertSame(fontFailure, fontError, "Font callback must preserve the original Java exception");
        }
    }
}
