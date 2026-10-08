package net.gamatron.ujr.platform.jni;

import net.gamatron.ujr.api.UltralightConfigBuilder;
import net.gamatron.ujr.api.UltralightPlatform;
import net.gamatron.ujr.api.UltralightRenderer;
import net.gamatron.ujr.api.UltralightResources;
import net.gamatron.ujr.api.UltralightViewConfigBuilder;
import net.gamatron.ujr.api.filesystem.UltralightFilesystem;
import net.gamatron.ujr.api.util.NioUltralightBuffer;
import net.gamatron.ujr.api.util.UltralightBuffer;
import net.gamatron.ujr.core.UltralightJava;
import net.gamatron.ujr.core.platform.PlatformEnvironment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JSContextLockTest {
    @TempDir Path cache;

    @Test
    void lockedContextProvidesDirectAccessToThePageAndClosesDeterministically() throws Exception {
        try (var runtime = new UltralightJava(PlatformEnvironment.load())) {
            runtime.activate();
            var platform = UltralightPlatform.instance();
            platform.setFilesystem(new UltralightFilesystem() {
                @Override public boolean fileExists(String path) {
                    return path.startsWith("resources/") && UltralightResources.getResource(path.substring("resources/".length())) != null;
                }
                @Override public String getFileMimeType(String path) { return "application/octet-stream"; }
                @Override public String getFileCharset(String path) { return "utf-8"; }
                @Override public UltralightBuffer openFile(String path) throws IOException {
                    var resource = UltralightResources.getResource(path.substring("resources/".length()));
                    if (resource == null) throw new IOException(path);
                    byte[] bytes;
                    try (var stream = resource.toURL().openStream()) { bytes = stream.readAllBytes(); }
                    return new NioUltralightBuffer(ByteBuffer.allocateDirect(bytes.length).put(bytes).flip());
                }
            });
            platform.usePlatformFontLoader();
            platform.setConfig(new UltralightConfigBuilder().cachePath(cache.toString()).resourcePathPrefix("resources/").build());
            var renderer = UltralightRenderer.getOrCreate();
            var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().accelerated(false).build());
            view.loadHTML("<body>Before</body>", "file:///index.html");
            while (view.isLoading()) renderer.update();

            var context = view.lockJSContext();
            try (var bigint = context.evaluateScript("123456789012345678901234567890n",null,null,1)) {
                assertEquals(net.gamatron.ujr.api.javascript.JSType.BIG_INT,bigint.getType());
                assertEquals("123456789012345678901234567890",bigint.toString());
            }
            try (var global = context.getGlobalObject();
                 var documentValue = global.getProperty("document");
                 var document = documentValue.toObject();
                 var bodyValue = document.getProperty("body");
                 var body = bodyValue.toObject();
                 var newText = context.makeString("After")) {
                body.setProperty("textContent", newText);
                try (var actual = body.getProperty("textContent")) {
                    assertEquals("After", actual.toString());
                }
            } finally {
                context.close();
            }
            assertThrows(IllegalStateException.class, context::getGlobalObject);
        }
    }
}
