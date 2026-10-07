package net.gamatron.ujr.platform.jni;

import net.gamatron.ujr.api.*;
import net.gamatron.ujr.api.dom.*;
import net.gamatron.ujr.api.clipboard.*;
import net.gamatron.ujr.api.config.UlClipboardReadPolicy;
import net.gamatron.ujr.api.config.UlEditorCommand;
import net.gamatron.ujr.api.bitmap.UlBitmapFormat;
import net.gamatron.ujr.api.surface.*;
import net.gamatron.ujr.api.math.IntRect;
import net.gamatron.ujr.api.filesystem.UltralightFilesystem;
import net.gamatron.ujr.api.util.*;
import net.gamatron.ujr.core.UltralightJava;
import net.gamatron.ujr.core.platform.PlatformEnvironment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class DOMTest {
    @TempDir Path cache;

    @Test void domWorksWithoutJavascriptAndCallbacksSurviveNavigation() throws Exception {
        try (var runtime = new UltralightJava(PlatformEnvironment.load())) {
            runtime.activate();
            var platform = UltralightPlatform.instance();
            platform.setFilesystem(new UltralightFilesystem() {
                @Override public boolean fileExists(String path) { return path.startsWith("resources/") && UltralightResources.getResource(path.substring(10)) != null; }
                @Override public String getFileMimeType(String path) { return "application/octet-stream"; }
                @Override public String getFileCharset(String path) { return "utf-8"; }
                @Override public UltralightBuffer openFile(String path) throws IOException {
                    var resource = UltralightResources.getResource(path.substring(10));
                    if (resource == null) throw new IOException(path);
                    byte[] bytes;
                    try (var stream = resource.toURL().openStream()) { bytes = stream.readAllBytes(); }
                    return new NioUltralightBuffer(ByteBuffer.allocateDirect(bytes.length).put(bytes).flip());
                }
            });
            platform.usePlatformFontLoader();
            var surfaces = new java.util.ArrayList<PaddedSurface>();
            platform.setSurfaceFactory(new UltralightSurfaceFactory() {
                @Override public UltralightSurface createSurface(long width, long height) {
                    var surface = new PaddedSurface(width, height); surfaces.add(surface); return surface;
                }
                @Override public void destroySurface(UltralightSurface surface) {}
            });
            AtomicReference<ClipboardData> clipboard = new AtomicReference<>(ClipboardData.empty());
            AtomicInteger clipboardWrites = new AtomicInteger(), clipboardReads = new AtomicInteger();
            platform.setClipboard(new UltralightClipboard() {
                @Override public void clear() { clipboard.set(ClipboardData.empty()); }
                @Override public String readPlainText() { return clipboard.get().asText(); }
                @Override public void writePlainText(String text) { clipboard.set(ClipboardData.text(text)); }
                @Override public ClipboardData read() { clipboardReads.incrementAndGet(); return clipboard.get(); }
                @Override public void write(ClipboardData data) { clipboardWrites.incrementAndGet(); clipboard.set(data); }
            });
            platform.setConfig(new UltralightConfigBuilder().cachePath(cache.toString()).resourcePathPrefix("resources/").build());
            var renderer = UltralightRenderer.getOrCreate();
            renderer.setDisplayRefreshRate(7, 90);
            assertEquals(90, renderer.displayRefreshRate(7));
            renderer.setDisplayUsesCustomClock(7, true);
            assertTrue(renderer.displayUsesCustomClock(7));
            renderer.setDisplayUsesCustomClock(7, false);
            assertThrows(UnsupportedOperationException.class, renderer::endRenderTrace);
            for (var format : new UlBitmapFormat[]{UlBitmapFormat.RG8_UNORM, UlBitmapFormat.RGBA16F, UlBitmapFormat.RGBA16UI, UlBitmapFormat.RGBA32F}) {
                try (var bitmap = new net.gamatron.ujr.api.bitmap.UltralightBitmap(3, 2, format)) {
                    assertEquals(format, bitmap.format());
                    assertEquals(format.bytesPerPixel(), bitmap.bpp());
                    assertTrue(bitmap.rowBytes() >= 3L * format.bytesPerPixel());
                    assertEquals(2 * bitmap.rowBytes(), bitmap.size());
                }
            }
            try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(false).build());
                 var triggers = view.createDOMTriggers()) {
                AtomicInteger ready = new AtomicInteger(), clicks = new AtomicInteger();
                AtomicReference<DomEvent> borrowedEvent = new AtomicReference<>();
                assertTrue(triggers.onDOMReady(document -> ready.incrementAndGet()));
                assertTrue(triggers.on("#button", "click", 0, (event, button) -> {
                    borrowedEvent.set(event);
                    assertEquals("click", event.getType());
                    button.setTextContent("Žluťoučký 🐎");
                    clicks.incrementAndGet();
                }));
                assertTrue(view.attachDOMTriggers(triggers, 0));
                load(renderer, view, "<body><button id='button'>Before</button><input id='input'></body>");
                try (var document = view.domDocument(); var button = document.getElementById("button"); var input = document.querySelector("#input")) {
                    assertNotNull(document); assertTrue(document.isAlive());
                    assertTrue(input.setValue("Příliš žluťoučký 🐎", false));
                    assertEquals("Příliš žluťoučký 🐎", input.getValue());
                    assertTrue(input.getValidity().valid());
                    input.setAttribute("required", "");
                    input.setValue("", false);
                    assertTrue(input.getValidity().valueMissing());
                    assertFalse(input.getValidity().valid());
                    assertTrue(button.getValidity().valid());
                    try (var body = document.querySelector("body")) { assertNull(body.getValidity()); }
                    assertTrue(button.setStylePropertyColor("color", DomColor.rgba(1, 0, 0, 1), false));
                    assertEquals("rgb(255, 0, 0)", button.getComputedStyleProperty("color"));
                    int colorId = button.internStyleProperty("color");
                    assertTrue(colorId > 0);
                    assertTrue(button.setStylePropertyColorByID(colorId, DomColor.rgba(0, 1, 0, 1), false));
                    assertEquals("rgb(0, 255, 0)", button.getComputedStyleProperty("color"));
                    assertEquals(0, button.internStyleProperty("--custom"));
                    input.setAttribute("data-label", "Příliš 🐎");
                    assertArrayEquals("Příliš 🐎".getBytes(java.nio.charset.StandardCharsets.UTF_8), input.getAttributeUTF8("data-label"));
                    assertNull(input.getAttributeUTF8("missing"));
                    input.setAttribute("empty", "");
                    assertArrayEquals(new byte[0], input.getAttributeUTF8("empty"));
                    assertThrows(IllegalArgumentException.class, () -> button.setStylePropertyColor("color", null, false));
                    try (var range = document.createRange(); var node = button.asNode()) {
                        assertTrue(range.selectNodeContents(node));
                        assertEquals("Before", range.toString());
                        assertTrue(range.getClientRects().length > 0);
                        assertTrue(range.getClientRects()[0].height() > 0);
                        try (var other = range.cloneRange()) {
                            var comparison = range.compareBoundaryPoints(0, other);
                            assertTrue(comparison.success()); assertEquals(0, comparison.value());
                            other.collapse(false);
                            assertEquals(-1, range.compareBoundaryPoints(0, other).value());
                        }
                    }
                    assertTrue(button.classListAdd("active")); assertTrue(button.classListContains("active"));
                    var toggled = button.classListToggle("active", false);
                    assertTrue(toggled.success()); assertFalse(toggled.value());
                    var style = button.setStyleProperty("width", "80px", false);
                    assertTrue(style.success()); assertFalse(style.value());
                    assertEquals(80, button.getBoundingClientRect().width(), 1);
                    assertTrue(button.getBoundingClientRect().height() > 0);
                    assertThrows(DomException.class, () -> button.classListAdd("two tokens"));
                    try (var text = document.createTextNode("žluťoučký 🐎")) {
                        assertTrue(button.replaceChildren(new DomItem[]{DomItem.text("Literal <b> "), DomItem.node(text)}));
                        assertEquals("Literal <b> žluťoučký 🐎", button.getTextContent());
                        assertArrayEquals("Literal <b> žluťoučký 🐎".getBytes(java.nio.charset.StandardCharsets.UTF_8), button.getTextContentUTF8());
                        text.close();
                        assertThrows(IllegalStateException.class, () -> button.append(new DomItem[]{DomItem.node(text)}));
                    }
                    button.click();
                    assertEquals("Žluťoučký 🐎", button.getTextContent());
                    assertEquals(1, clicks.get());
                    assertTrue(borrowedEvent.get().isClosed());
                    assertThrows(IllegalStateException.class, borrowedEvent.get()::getType);
                    try (var elements = document.querySelectorAll("button, input")) { assertEquals(2, elements.getLength()); }
                    assertEquals(2, assertThrows(DomException.class, () -> document.querySelector("[")).code());
                    AtomicReference<Throwable> wrongThread = new AtomicReference<>();
                    var worker = new Thread(() -> { try { document.getTitle(); } catch (Throwable ex) { wrongThread.set(ex); } });
                    worker.start(); worker.join(); assertInstanceOf(IllegalStateException.class, wrongThread.get());
                    try (var listener = button.addEventListener("custom", 0, event -> { throw new IllegalStateException("DOM callback failure"); })) {
                        assertNotNull(listener);
                        assertThrows(IllegalStateException.class, () -> button.dispatchEvent("custom", 0));
                        listener.remove();
                    }
                    load(renderer, view, "<body><button id='button'>New page</button></body>");
                    assertFalse(document.isAlive()); assertFalse(button.isAlive());
                }
                assertEquals(2, ready.get());
                try (var document = view.domDocument(); var button = document.getElementById("button")) { button.click(); }
                assertEquals(2, clicks.get());
                view.detachDOMTriggers(triggers);
                try (var document = view.domDocument(); var button = document.getElementById("button")) { button.click(); }
                assertEquals(2, clicks.get());
            }
            try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().clipboardReadPolicy(UlClipboardReadPolicy.ALLOW).build())) {
                load(renderer, view, "<body><div id='rich' contenteditable><b>Žluťoučký 🐎</b></div></body>");
                view.focus();
                view.evaluateScript("document.getElementById('rich').focus()");
                assertTrue(view.executeEditingCommand(UlEditorCommand.SELECT_ALL));
                assertTrue(view.canExecuteEditingCommand(UlEditorCommand.COPY));
                assertTrue(view.executeEditingCommand(UlEditorCommand.COPY));
                assertEquals(1, clipboardWrites.get());
                assertEquals("Žluťoučký 🐎", clipboard.get().asText());
                assertTrue(java.util.Arrays.asList(clipboard.get().types()).contains("text/html"));
                assertEquals("file:///dom-test.html", clipboard.get().sourceUrl());
                clipboard.set(new ClipboardData(new String[]{"text/html", "text/plain", "application/octet-stream"}, new Object[]{"<i>Pasted 🐎</i>", "Pasted 🐎", new byte[]{0, 1, -1}}, "file:///source.html"));
                assertTrue(view.executeEditingCommand(UlEditorCommand.PASTE));
                assertTrue(clipboardReads.get() > 0);
                try (var document = view.domDocument(); var element = document.getElementById("rich")) { assertEquals("Pasted 🐎", element.getTextContent()); }
            }
            try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(false).build());
                 var childBuilder = view.createDOMDataTypeBuilder("Caption");
                 var builder = view.createDOMDataTypeBuilder("Hud");
                 var context = view.createDOMDataContext()) {
                assertTrue(childBuilder.addField("caption", DomDataValueKind.STRING, 0));
                try (var childType = childBuilder.build()) {
                    assertTrue(builder.addField("health", DomDataValueKind.INT64, 1));
                    assertTrue(builder.addObject("child", childType, false));
                }
                assertTrue(builder.addField("color", DomDataValueKind.COLOR, 0));
                assertTrue(builder.addField("width", DomDataValueKind.STYLE_VALUE, 0));
                assertTrue(builder.addEnumField("state", new String[]{"ready", "žluťoučký 🐎"}, 0));
                AtomicInteger health = new AtomicInteger(80);
                AtomicReference<DomDataRecord> escapedChild = new AtomicReference<>();
                try (var type = builder.build();
                     var binding = context.bind("hud", type, record -> {
                         record.setInt64(0, health.get());
                         record.setColor(2, DomColor.rgba(0.25f, 0.5f, 0.75f, 1));
                         assertEquals(DomColor.rgba(0.25f, 0.5f, 0.75f, 1), record.getColor(2));
                         record.setStyle(3, 42, 1);
                         assertEquals(new DomStyleValue(42, 1), record.getStyle(3));
                         var child = record.getChild(1);
                         child.setString(0, "Žluťoučký 🐎");
                         var old = escapedChild.getAndSet(child);
                         if (old != null) old.close();
                     })) {
                    assertEquals("Hud", type.getName());
                    assertEquals("health", type.getEntryName(0));
                    assertEquals(1, type.getEntryMetadataCount(4));
                    assertEquals(new DomMetadata("enum", "ready,žluťoučký 🐎"), type.getEntryMetadata(4, 0));
                    assertNull(type.getEntryMetadata(4, 1));
                    assertEquals(DomDataValueKind.INT64, type.getEntryKind(0));
                    assertEquals("hud", binding.getName());
                    AtomicReference<DomDataValue> changed = new AtomicReference<>();
                    java.util.function.BiConsumer<Integer, DomDataValue> onChange = (slot, value) -> {
                        assertEquals(0, slot); assertEquals(DomDataValueKind.INT64, value.kind());
                        changed.set(value); health.set(Math.toIntExact((Long)value.value()));
                    };
                    assertNull(binding.getChangeCallback());
                    binding.setChangeCallback(onChange);
                    assertSame(onChange, binding.getChangeCallback());
                    context.defineFormat("hp", value -> value.value() + " 🐎");
                    assertTrue(view.attachDOMDataContext(context, 0));
                    assertThrows(IllegalStateException.class, context::acquirePublished);
                    try (var alias = binding.getContext()) { assertThrows(IllegalStateException.class, alias::acquirePublished); }
                    load(renderer, view, "<body><p id='model'>{{hud.health|hp}} / {{hud.child.caption}}</p></body>");
                    context.sync(); paint(renderer, view);
                    try (var document = view.domDocument(); var model = document.getElementById("model")) {
                        assertEquals("80 🐎 / Žluťoučký 🐎", model.getTextContent());
                        assertTrue(context.stageChangeInt64(binding, 0, 42)); context.sync(); paint(renderer, view);
                        assertEquals("42 🐎 / Žluťoučký 🐎", model.getTextContent());
                        assertEquals(new DomDataValue(DomDataValueKind.INT64, 42L), changed.get());
                    }
                    assertThrows(IllegalStateException.class, () -> escapedChild.get().getString(0));
                    escapedChild.get().close();
                    AtomicReference<DomDocument> taskDocument = new AtomicReference<>();
                    AtomicInteger once = new AtomicInteger();
                    context.postTask(document -> {
                        taskDocument.set(document);
                        try (var model = document.getElementById("model")) { assertEquals("42 🐎 / Žluťoučký 🐎", model.getTextContent()); }
                    });
                    context.postTaskOnce(document -> { assertNull(document); once.incrementAndGet(); });
                    paint(renderer, view);
                    assertEquals(1, once.get());
                    assertNotNull(taskDocument.get());
                    assertThrows(IllegalStateException.class, () -> taskDocument.get().getTitle());
                    binding.setChangeCallback((slot, value) -> { throw new IllegalStateException("change callback failure"); });
                    assertTrue(context.stageChangeInt64(binding, 0, 43));
                    assertEquals("change callback failure", assertThrows(IllegalStateException.class, context::sync).getMessage());
                    binding.setChangeCallback(null);
                    assertNull(binding.getChangeCallback());
                    context.defineFormat("hp", null);
                    view.detachDOMDataContext(context);
                }
            }
            try (var view = renderer.createView(160, 100, new UltralightViewConfigBuilder().enableJavascript(false).build());
                 var rowBuilder = view.createDOMDataTypeBuilder("TableRow");
                 var payloadBuilder = view.createDOMDataTypeBuilder("UpdatePayload");
                 var builder = view.createDOMDataTypeBuilder("Tables");
                 var context = view.createDOMDataContext()) {
                assertTrue(rowBuilder.addField("caption", DomDataValueKind.STRING, 0));
                assertTrue(rowBuilder.addAction("choose", null, false));
                try (var rowType = rowBuilder.build()) {
                    assertTrue(builder.addField("number", DomDataValueKind.INT64, 0));
                    assertTrue(builder.addObject("child", rowType, true));
                    assertTrue(builder.addList("rows", rowType, DomDataValueKind.STRING));
                    assertTrue(builder.addField("enabled", DomDataValueKind.BOOL, 0));
                    assertTrue(builder.addField("fraction", DomDataValueKind.DOUBLE, 0));
                    assertTrue(builder.addField("color", DomDataValueKind.COLOR, 0));
                    assertTrue(builder.addField("width", DomDataValueKind.STYLE_VALUE, 0));
                }
                payloadBuilder.addField("caption", DomDataValueKind.STRING, 0);
                payloadBuilder.addField("enabled", DomDataValueKind.BOOL, 0);
                payloadBuilder.addField("count", DomDataValueKind.INT64, 0);
                payloadBuilder.addField("fraction", DomDataValueKind.DOUBLE, 0);
                try (var payloadType = payloadBuilder.build()) { assertTrue(builder.addAction("update", payloadType, false)); }
                AtomicInteger number = new AtomicInteger(7);
                try (var type = builder.build(); var binding = context.bind("tables", type, record -> {
                    record.setInt64(0, number.get()); record.setPresent(1, true);
                    try (var child = record.getChild(1)) { child.setString(0, "Child 🐎"); }
                    record.listBegin(2, 1);
                    try (var row = record.listRowKeyString(2, "key 🐎")) { row.setString(0, "Row " + number.get()); }
                    record.listEnd(2);
                    record.setBool(3, true); record.setDouble(4, 0.125);
                    record.setColor(5, DomColor.rgba(0, 0.5f, 1, 1)); record.setStyle(6, 18, 1);
                })) {
                    context.sync();
                    try (var table = binding.getStagingTable(); var child = table.getChild(1); var row = table.getListRow(2, 0);
                         var retained = context.retain(); var borrowed = context.borrow(); var fromBinding = binding.getContext()) {
                        assertEquals(7, table.getInt64(0)); assertTrue(table.isPresent(1));
                        assertEquals("Child 🐎", child.getString(0)); assertEquals("Row 7", row.getString(0));
                        assertEquals(1, table.getListCount(2)); assertEquals("key 🐎", table.getListRowKeyString(2, 0));
                        assertNull(table.getListRow(2, 1)); assertTrue(table.getBool(3)); assertEquals(0.125, table.getDouble(4));
                        assertEquals(DomColor.rgba(0, 0.5f, 1, 1), table.getColor(5)); assertEquals(new DomStyleValue(18, 1), table.getStyle(6));
                        retained.acquirePublished();
                        try (var published = context.getPublishedTable("tables"); var publishedRow = published.getListRow(2, 0)) {
                            assertEquals(7, published.getInt64(0)); assertEquals("Row 7", publishedRow.getString(0));
                            number.set(8); fromBinding.sync();
                            assertThrows(IllegalStateException.class, () -> row.getString(0));
                            assertEquals(8, table.getInt64(0)); assertEquals("Child 🐎", child.getString(0));
                            assertEquals(7, published.getInt64(0)); // producer sync keeps the acquired snapshot
                            borrowed.acquirePublished();
                            assertThrows(IllegalStateException.class, () -> published.getInt64(0));
                            assertThrows(IllegalStateException.class, () -> publishedRow.getString(0));
                        }
                        try (var published = retained.getPublishedTable("tables")) {
                            assertEquals(8, published.getInt64(0));
                            assertTrue(view.attachDOMDataContext(context, 0));
                            assertThrows(IllegalStateException.class, () -> published.getInt64(0));
                            assertThrows(IllegalStateException.class, retained::acquirePublished);
                            view.detachDOMDataContext(borrowed);
                            assertTrue(context.acquirePublished() > 0);
                        }
                        AtomicReference<DomDataActionSource> rowSource = new AtomicReference<>();
                        binding.setActionCallback(action -> {
                            assertEquals(1, action.slot()); assertEquals(0, action.payload().length);
                            rowSource.set(action.source());
                            assertEquals(new DomDataActionSource(2, true, 0, "key 🐎"), action.source());
                            try (var selectedRow = action.staging().getListRow(2, 0)) { assertEquals("Row 8", selectedRow.getString(0)); }
                        });
                        assertTrue(view.attachDOMDataContext(context, 0));
                        load(renderer, view, "<body><div id='rows' ul-for='tables.rows'><template><button ul-on:click='choose'>{{caption}}</button></template></div></body>");
                        context.sync(); paint(renderer, view);
                        try (var document = view.domDocument(); var button = document.querySelector("#rows > button")) {
                            assertNotNull(button); assertEquals("Row 8", button.getTextContent()); button.click();
                        }
                        context.sync(); assertNotNull(rowSource.get());
                        view.detachDOMDataContext(context);
                        binding.setActionCallback(null); assertNull(binding.getActionCallback());
                        var payload = new DomDataPayload[]{
                            new DomDataPayload("caption", new DomDataValue(DomDataValueKind.STRING, "Payload\0🐎")),
                            new DomDataPayload("enabled", new DomDataValue(DomDataValueKind.BOOL, true)),
                            new DomDataPayload("count", new DomDataValue(DomDataValueKind.INT64, 0x123456789abL)),
                            new DomDataPayload("fraction", new DomDataValue(DomDataValueKind.DOUBLE, 0.125))
                        };
                        AtomicInteger actions = new AtomicInteger();
                        AtomicReference<DomDataAction> escaped = new AtomicReference<>();
                        AtomicReference<DomDataTable> escapedRow = new AtomicReference<>();
                        try (var bindingAlias = binding.retain()) {
                            java.util.function.Consumer<DomDataAction> onAction = action -> {
                                int call = actions.incrementAndGet();
                                assertEquals(7, action.slot()); assertNull(action.source());
                                assertEquals(8, action.staging().getInt64(0));
                                var received = java.util.Arrays.stream(action.payload()).collect(java.util.stream.Collectors.toMap(DomDataPayload::name, DomDataPayload::value));
                                for (var field : payload) assertEquals(field.value(), received.get(field.name()));
                                escaped.set(action);
                                var previous = escapedRow.getAndSet(action.staging().getListRow(2, 0));
                                if (previous != null) previous.close();
                                assertEquals("Row 8", escapedRow.get().getString(0));
                                if (call == 4) {
                                    bindingAlias.close();
                                    assertThrows(IllegalStateException.class, () -> action.staging().getInt64(0));
                                }
                            };
                            assertNull(binding.getActionCallback());
                            binding.setActionCallback(onAction); assertSame(onAction, bindingAlias.getActionCallback());
                            assertThrows(net.gamatron.ujr.platform.jni.exception.CPPException.class, () -> context.postActionWithPayload(binding, 7,
                                new DomDataPayload[]{new DomDataPayload("count", new DomDataValue(DomDataValueKind.INT64, "wrong"))}));
                            assertTrue(context.postActionWithPayload(binding, 7, payload));
                            assertTrue(context.postActionByName("tables", "update", payload));
                            context.sync(); assertEquals(2, actions.get());
                            assertTrue(escaped.get().staging().isClosed());
                            assertThrows(IllegalStateException.class, () -> escapedRow.get().getString(0));
                            assertEquals(payload[0].value(), java.util.Arrays.stream(escaped.get().payload()).filter(field -> field.name().equals("caption")).findFirst().orElseThrow().value());
                            binding.close(); // callback remains valid through another owning alias
                            assertTrue(context.postActionByName("tables", "update", payload));
                            context.sync(); assertEquals(3, actions.get());
                            assertTrue(context.postActionByName("tables", "update", payload));
                            context.sync(); assertEquals(4, actions.get());
                            escapedRow.get().close();
                        }
                        assertThrows(IllegalStateException.class, () -> table.getInt64(0));
                        assertThrows(IllegalStateException.class, () -> child.getString(0));
                    }
                }
            }
            try (var view = renderer.createView(160, 100, new UltralightViewConfigBuilder().build())) {
                try (var owner = view.createDOMDataContext(); var borrowed = owner.borrow()) {
                    assertTrue(view.attachDOMDataContext(owner, 0));
                    assertThrows(IllegalStateException.class, borrowed::acquirePublished);
                    owner.close(); // final owning close detaches; a borrowed context remains safe
                    assertDoesNotThrow(borrowed::acquirePublished);
                }
                var surface = surfaces.get(surfaces.size() - 1);
                load(renderer, view, "<style>html,body{margin:0}div{height:40px}</style><div style='background:red'></div><div style='background:lime'></div><div style='background:blue;height:300px'></div>");
                paint(renderer, view);
                assertEquals(0xffff0000, surface.pixel(10, 10));
                view.evaluateScript("window.scrollTo(0,40)"); paint(renderer, view);
                assertEquals(0xff00ff00, surface.pixel(10, 10));
                view.evaluateScript("window.scrollTo(0,80)"); paint(renderer, view);
                assertEquals(0xff0000ff, surface.pixel(10, 10));
                view.evaluateScript("window.scrollTo(0,40)"); paint(renderer, view);
                assertEquals(0xff00ff00, surface.pixel(10, 10));
                assertTrue(surface.scrolls > 0, "SDK must exercise custom Surface::Scroll");
                surface.checkPadding();
            }
        }
    }

    private static void load(UltralightRenderer renderer, UltralightView view, String html) throws Exception {
        view.loadHTML(html, "file:///dom-test.html");
        long deadline = System.nanoTime() + 10_000_000_000L;
        do {
            renderer.update();
            if (System.nanoTime() > deadline) fail("DOM page did not finish loading");
            Thread.sleep(1);
        } while (view.isLoading());
    }

    private static void paint(UltralightRenderer renderer, UltralightView view) throws Exception {
        for (int i = 0; i < 12; i++) {
            renderer.update(); renderer.refreshDisplay(view.displayId()); renderer.render(); Thread.sleep(3);
        }
    }

    private static final class PaddedSurface implements UltralightSurface {
        private int width, height, pitch, scrolls;
        private ByteBuffer pixels;
        private IntRect dirty = new IntRect();
        PaddedSurface(long width, long height) { resize(width, height); }
        @Override public long width() { return width; }
        @Override public long height() { return height; }
        @Override public long rowBytes() { return pitch; }
        @Override public long size() { return pixels.capacity(); }
        @Override public UltralightBuffer lockPixels() { return new NioUltralightBuffer(pixels.duplicate()); }
        @Override public void resize(long width, long height) {
            this.width = Math.toIntExact(width); this.height = Math.toIntExact(height); pitch = this.width * 4 + 64;
            pixels = ByteBuffer.allocateDirect(pitch * this.height);
            for (int i = 0; i < pixels.capacity(); i++) pixels.put(i, (byte)0x5a);
        }
        @Override public boolean scroll(IntRect bounds, int dx, int dy) { scrolls++; return false; }
        @Override public void setDirtyBounds(IntRect bounds) {
            dirty = new IntRect(0, 0, width, height);
        }
        @Override public IntRect dirtyBounds() { return dirty; }
        @Override public void clearDirtyBounds() { dirty = new IntRect(); }
        int pixel(int x, int y) {
            int offset = y * pitch + x * 4;
            return ((pixels.get(offset + 3) & 255) << 24) | ((pixels.get(offset + 2) & 255) << 16)
                    | ((pixels.get(offset + 1) & 255) << 8) | (pixels.get(offset) & 255);
        }
        void checkPadding() {
            for (int y = 0; y < height; y++) for (int x = width * 4; x < pitch; x++) assertEquals((byte)0x5a, pixels.get(y * pitch + x));
        }
    }
}
