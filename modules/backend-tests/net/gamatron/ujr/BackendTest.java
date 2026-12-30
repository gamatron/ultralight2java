package net.gamatron.ujr;

import net.gamatron.ujr.api.*;
import net.gamatron.ujr.api.config.*;
import net.gamatron.ujr.api.dom.*;
import net.gamatron.ujr.api.filesystem.UltralightFilesystem;
import net.gamatron.ujr.api.gpu.*;
import net.gamatron.ujr.api.listener.UltralightLoadListener;
import net.gamatron.ujr.api.util.*;
import net.gamatron.ujr.core.UltralightJava;
import net.gamatron.ujr.core.platform.PlatformEnvironment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.*;
import java.nio.file.*;
import java.util.*;

import static java.nio.charset.StandardCharsets.UTF_8;
import static net.gamatron.ujr.api.gpu.GPUCommandLayout.*;
import static org.junit.jupiter.api.Assertions.*;

/** The same public-API fixture runs in separate JVMs with each provider alone. */
class BackendTest {
    @TempDir Path cache;

    private static class Resources implements UltralightFilesystem {
        private final Path root = Path.of(System.getProperty("ujr.ultralightDir")).resolve("resources");
        private Path resolve(String name) throws IOException {
            Path file = root.getParent().resolve(name).normalize();
            if (!file.startsWith(root)) throw new IOException(name);
            return file;
        }
        public boolean fileExists(String path) {
            try { return Files.isRegularFile(resolve(path)); }
            catch (IOException outsideResources) { return false; }
        }
        public String getFileMimeType(String path) { return "application/octet-stream"; }
        public String getFileCharset(String path) { return "utf-8"; }
        public UltralightBuffer openFile(String path) throws IOException {
            var bytes = Files.readAllBytes(resolve(path));
            return new NioUltralightBuffer(ByteBuffer.allocateDirect(bytes.length).put(bytes).flip());
        }
    }

    private static class Driver implements UltralightGPUDriver {
        final Set<Integer> textures = new HashSet<>(), geometry = new HashSet<>();
        final Map<Integer, Integer> targets = new HashMap<>();
        boolean syncing, drew;

        public void beginSynchronize() { assertFalse(syncing); syncing = true; }
        public void endSynchronize() { assertTrue(syncing); syncing = false; }
        public void createTexture(int id, int w, int h, int stride, int format, ByteBuffer pixels) {
            assertTrue(textures.add(id));
            if (pixels != null) assertEquals(stride * h, pixels.remaining());
        }
        public void createTexture(int id, int w, int h, int stride, int format, ByteBuffer pixels, int flags) {
            createTexture(id, w, h, stride, format, pixels);
        }
        public void updateTexture(int id, int w, int h, int row, int format, ByteBuffer pixels) {
            assertTrue(textures.contains(id));
            assertEquals(row * h, pixels.remaining());
        }
        public void destroyTexture(int id) { assertTrue(textures.remove(id)); }
        public void createRenderBuffer(int id, int texture, int w, int h) {
            assertTrue(textures.contains(texture));
            targets.put(id, texture);
        }
        public void destroyRenderBuffer(int id) { assertNotNull(targets.remove(id)); }
        public void createGeometry(int id, int format, ByteBuffer vertices, ByteBuffer indices) {
            assertTrue(geometry.add(id));
            updateGeometry(id, format, vertices, indices);
        }
        public void updateGeometry(int id, int format, ByteBuffer vertices, ByteBuffer indices) {
            assertTrue(geometry.contains(id));
            assertTrue(vertices.isDirect() && indices.isDirect());
            assertEquals(0, indices.remaining() % Integer.BYTES);
        }
        public void destroyGeometry(int id) { assertTrue(geometry.remove(id)); }
        public void updateCommandList(ByteBuffer commands) {
            assertTrue(syncing);
            commands.order(ByteOrder.nativeOrder());
            assertEquals(0, commands.remaining() % SIZE);
            for (int p = 0; p < commands.limit(); p += SIZE) {
                if (commands.get(p + TYPE) != 1) continue;
                assertTrue(targets.containsKey(commands.getInt(p + RENDER_BUFFER)));
                assertTrue(geometry.contains(commands.getInt(p + GEOMETRY)));
                assertTrue(commands.getInt(p + INDEX_COUNT) > 0);
                assertEquals(2f / commands.getInt(p + WIDTH), commands.getFloat(p + TRANSFORM), 0.0001f);
                drew = true;
            }
        }
    }

    private static void checkPageBridge(UltralightRenderer renderer) throws Exception {
        try (var view = renderer.createView(32, 24, new UlViewConfig())) {
            view.loadHTML("<div id='target'></div>");
            long deadline = System.nanoTime() + 5_000_000_000L;
            do {
                renderer.update();
            } while (view.isLoading() && System.nanoTime() < deadline);
            assertFalse(view.isLoading());
            assertEquals("25", view.evaluateScript("12 + 13"));
            try (var context = view.jsContext();
                 var bridge = context.evaluate("({ echo(value) { return value; } })", "bridge.js");
                 var function = bridge.getProperty("echo");
                 var argument = context.createValueString("ž\0🐎");
                 var result = function.call(bridge, new DomJSValue[]{argument})) {
                assertEquals("ž\0🐎", result.toScriptString());
                var error = assertThrows(DomJSException.class,
                        () -> context.evaluate("throw new Error('test')", "bridge.js"));
                assertEquals("test", error.getMessage());
                assertEquals("bridge.js", error.sourceURL());
                // Reusing the argument and exception slots must not leak the previous call's state.
                try (var noArgs = function.call(bridge, new DomJSValue[0]);
                     var number = context.createValueNumber(1.25);
                     var echoed = function.call(bridge, new DomJSValue[]{number})) {
                    assertEquals("undefined", noArgs.toScriptString());
                    assertEquals(1.25, echoed.toNumber());
                }
            }
        }
    }

    @Test void gpuDomAndPageBridge() throws Exception {
        var driver = new Driver();
        try (var runtime = new UltralightJava(PlatformEnvironment.load())) {
            runtime.activate();
            var platform = UltralightPlatform.instance();
            platform.setFilesystem(new Resources());
            platform.usePlatformFontLoader();
            var config = new UlConfig();
            config.cachePath = cache.toString();
            platform.setConfig(config);
            platform.setGPUDriver(driver);
            var settings = new UlViewConfig();
            settings.enableJavascript = false;
            settings.isAccelerated = true;
            try (var renderer = UltralightRenderer.getOrCreate()) {
                try (var view = renderer.createView(32, 24, settings)) {
                    var ready = new UltralightLoadListener() {
                        boolean loaded;
                        @Override public void onDOMReady(UltralightView caller, long id, boolean main, String url) {
                            loaded |= main;
                        }
                    };
                    view.setLoadListener(ready);
                    view.loadHTML("<div id='hud' class='' style='background:red'>ž🐎</div>");
                    long deadline = System.nanoTime() + 5_000_000_000L;
                    while ((!ready.loaded || !driver.drew) && System.nanoTime() < deadline) {
                        renderer.update();
                        renderer.refreshDisplay(0);
                        renderer.render();
                        Thread.sleep(5);
                    }
                    assertTrue(ready.loaded && driver.drew);
                    assertFalse(driver.syncing);
                    var target = view.renderTarget();
                    assertFalse(target.empty);
                    assertEquals(target.textureId, driver.targets.get(target.renderBufferId));
                    assertEquals(view.width(), target.width);
                    try (var doc = view.domDocument(); var el = doc.querySelector("#hud")) {
                        assertEquals("ž🐎", el.getTextContent());
                        assertTrue(el.getBoundingClientRect().width() > 0);
                        el.replaceChildren(new DomItem[] { DomItem.text("one"), DomItem.text("two") });
                        assertEquals("onetwo", el.getTextContent());
                        el.replaceChildren(new DomItem[0]);
                        assertEquals("", el.getTextContent());
                        assertEquals("hud", el.getAttribute("id"));
                        assertEquals("background:red", el.getAttribute("style"));
                        assertEquals("", el.getAttribute("class"));
                        assertArrayEquals(new byte[0], el.getAttributeUTF8("class"));
                        assertTrue(el.removeAttribute("class"));
                        assertNull(el.getAttribute("class"));
                        assertNull(el.getAttributeUTF8("class"));
                        String unicode = "Příliš 🐎".repeat(100);
                        for (String name : List.of("class", "data-label")) {
                            assertTrue(el.setAttribute(name, unicode));
                            assertEquals(unicode, el.getAttribute(name));
                            assertArrayEquals(unicode.getBytes(UTF_8), el.getAttributeUTF8(name));
                        }
                        assertThrows(IllegalArgumentException.class, () -> el.getAttribute("id\0extra"));
                        assertEquals(2, assertThrows(DomException.class, () -> doc.querySelector("[")).code());
                        try (var other = el.retain()) {
                            other.setTextContent("a\0b");
                            assertEquals("a\0b", el.getTextContent());
                        }
                        assertEquals("hud", el.getAttribute("id"));
                        try (var node = el.asNode(); var same = node.asElement()) {
                            assertTrue(el.isSame(same));
                            assertEquals(new DomBooleanResult(true, true), same.toggleAttribute("hidden", true));
                            assertEquals(new DomBooleanResult(true, false), el.toggleAttribute("hidden", null));
                            assertFalse(same.hasAttribute("hidden"));
                        }
                        // A large temporary must neither alias a returned byte array nor corrupt a later short read.
                        byte[] saved = el.getAttributeUTF8("class");
                        String large = "☀🐎".repeat(4096);
                        assertTrue(el.setAttribute("class", large));
                        assertEquals(large, el.getAttribute("class"));
                        assertTrue(el.setAttribute("class", "x"));
                        assertEquals("x", el.getAttribute("class"));
                        assertArrayEquals(unicode.getBytes(UTF_8), saved);
                    }
                    view.setLoadListener(null);
                }
                checkPageBridge(renderer);
                // Let the SDK dispatch pending GPU deletions while the driver still exists.
                for (int i = 0; i < 5 && !driver.geometry.isEmpty(); i++) {
                    renderer.update();
                    renderer.refreshDisplay(0);
                    renderer.purgeMemory();
                    renderer.render();
                }
            }
        }
        assertFalse(driver.syncing);
        assertTrue(driver.geometry.isEmpty());
        assertTrue(driver.targets.isEmpty());
    }
}
