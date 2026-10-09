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

    private void verifyFontFiles() throws Exception {
        var path = cache.resolve("font-🐎.ttc");
        java.nio.file.Files.write(path, new byte[]{1,2,3,4});
        long pathHash;
        try (var file = net.gamatron.ujr.api.font.UltralightFontFile.fromFilePath(path.toString(), 2)) {
            assertFalse(file.isInMemory()); assertEquals(path.toString(), file.filePath());
            assertEquals(2, file.faceIndex()); assertNull(file.buffer()); pathHash = file.hash();
            assertTrue(pathHash >= 0 && pathHash <= 0xffffffffL);
        }
        try (var file = net.gamatron.ujr.api.font.UltralightFontFile.fromFilePath(path.toString())) {
            assertEquals(-1, file.faceIndex()); assertEquals(pathHash, file.hash(), "Path hash excludes face index");
        }
        var bytes = ByteBuffer.wrap(new byte[]{10,20,30,40}); bytes.position(1); bytes.limit(3);
        var source = net.gamatron.ujr.api.font.UltralightFontSource.fromBuffer(bytes, 3);
        assertEquals(1, bytes.position()); bytes.put(1, (byte)99);
        var file = net.gamatron.ujr.api.font.UltralightFontFile.create(source);
        assertTrue(file.isInMemory()); assertEquals("", file.filePath()); assertEquals(3, file.faceIndex());
        var buffer = file.buffer(); assertNotNull(buffer); file.close(); assertTrue(file.isClosed());
        assertThrows(IllegalStateException.class, file::faceIndex);
        try (buffer) { var data = buffer.asByteBuffer(); assertEquals(2,data.remaining()); assertEquals(20,data.get(0)); assertEquals(30,data.get(1)); }
        var original = new NioUltralightBuffer(ByteBuffer.wrap(new byte[]{5,6,7}));
        try (var copy = net.gamatron.ujr.api.font.UltralightFontFile.fromBuffer(original)) {
            original.asByteBuffer().put(0,(byte)99); original.close(); assertEquals(-1,copy.faceIndex());
            try (var data = copy.buffer()) { assertEquals(5,data.asByteBuffer().get(0)); }
        }
        assertThrows(IllegalArgumentException.class, () -> net.gamatron.ujr.api.font.UltralightFontSource.fromFilePath("font.ttf", -2));
        assertThrows(IllegalArgumentException.class, () -> net.gamatron.ujr.api.font.UltralightFontSource.fromFilePath(""));
        assertThrows(NullPointerException.class, () -> net.gamatron.ujr.api.font.UltralightFontSource.fromBuffer(null));
    }


    @Test void domWorksWithoutJavascriptAndCallbacksSurviveNavigation() throws Exception {
        try (var runtime = new UltralightJava(PlatformEnvironment.load())) {
            runtime.activate();
            var platform = UltralightPlatform.instance();
            platform.setFilesystem(new UltralightFilesystem() {
                @Override public boolean fileExists(String path) { if (path.endsWith("sdk2-test.imgsrc")) return true; return path.startsWith("resources/") && UltralightResources.getResource(path.substring(10)) != null; }
                @Override public String getFileMimeType(String path) { return "application/octet-stream"; }
                @Override public String getFileCharset(String path) { return "utf-8"; }
                @Override public UltralightBuffer openFile(String path) throws IOException {
                    if (path.endsWith("sdk2-test.imgsrc")) {
                        byte[] data = "IMGSRC-V1\nsdk2-custom\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
                        return new NioUltralightBuffer(ByteBuffer.allocateDirect(data.length).put(data).flip());
                    }
                    var resource = UltralightResources.getResource(path.substring(10));
                    if (resource == null) throw new IOException(path);
                    byte[] bytes;
                    try (var stream = resource.toURL().openStream()) { bytes = stream.readAllBytes(); }
                    return new NioUltralightBuffer(ByteBuffer.allocateDirect(bytes.length).put(bytes).flip());
                }
            });
            platform.usePlatformFontLoader();
            verifyFontFiles();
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
            verifyProfilerRestrictions(platform);
            verifyAudioRestrictions(platform);
            var threads = new ThreadFactoryProbe(platform, runtime);
            assertNull(platform.threadFactory()); platform.setThreadFactory(threads); assertSame(threads, platform.threadFactory());
            var renderer = UltralightRenderer.getOrCreate();
            assertThrows(net.gamatron.ujr.platform.jni.exception.CPPException.class, () -> platform.setThreadFactory(null));
            verifyThreadFactoryWorker(renderer, threads);
            verifyColorHelpers();
            verifyURLs();
            verifyImageSources(platform, renderer, surfaces);
            verifyBitmapEncoding();
            verifyGCListenerAdapter(runtime, renderer);
            verifyProfilerAdapter(runtime, platform, renderer);
            verifyAudioAdapter(runtime, platform, renderer);
            verifyRendererTasks(renderer);
            verifyDownloads(renderer);
            verifyGamepad(renderer);
            verifyScriptBuffers(renderer);
            verifyScriptRuntime(renderer);
            verifyScriptAPI(renderer);
            verifyScriptAsyncAPI(renderer);
            verifyScriptAPIEvents(renderer);
            verifyScriptAPIInjection(renderer);
            verifyScriptClasses(renderer);
            verifyScriptClassFailures(renderer);
            verifyPageScriptHandles(renderer);
            verifyEditor(renderer, surfaces);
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
            try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(false).build());
                 var builder = view.createDOMDataTypeBuilder("WorkerModel");
                 var context = view.createDOMDataContextThreadSafe();
                 var plainContext = view.createDOMDataContext();
                 var workers = java.util.concurrent.Executors.newFixedThreadPool(3)) {
                builder.addField("counter", DomDataValueKind.INT64, 1);
                AtomicInteger counter = new AtomicInteger(), entered = new AtomicInteger(), walks = new AtomicInteger();
                AtomicReference<Thread> walkedOn = new AtomicReference<>();
                try (var type = builder.build(); var binding = workers.submit(() -> context.bind("worker", type, record -> {
                    walkedOn.set(Thread.currentThread()); walks.incrementAndGet(); record.setInt64(0, counter.get());
                })).get(5, java.util.concurrent.TimeUnit.SECONDS)) {
                    var jobs = new java.util.ArrayList<java.util.concurrent.Future<?>>();
                    for (int job = 0; job < 3; job++) jobs.add(workers.submit(() -> {
                        for (int tick = 0; tick < 10; tick++) {
                            context.withOwnerTurn(() -> {
                                assertEquals(1, entered.incrementAndGet());
                                try { counter.incrementAndGet(); context.getGeneration(); Thread.yield(); }
                                finally { entered.decrementAndGet(); }
                            });
                            context.sync();
                        }
                    }));
                    for (var job : jobs) job.get(10, java.util.concurrent.TimeUnit.SECONDS);
                    assertEquals(30, counter.get()); assertEquals(30, walks.get());
                    assertNotSame(Thread.currentThread(), walkedOn.get());
                    try (var other = view.createDOMDataContextThreadSafe(); var foreign = other.bind("foreign", type, record -> record.setInt64(0, -1))) {
                        var start = new java.util.concurrent.CountDownLatch(1);
                        var left = workers.submit(() -> {
                            start.await();
                            for (int i = 0; i < 20; i++) assertFalse(context.stageChangeInt64(foreign, 0, 1));
                            return null;
                        });
                        var right = workers.submit(() -> {
                            start.await();
                            for (int i = 0; i < 20; i++) assertFalse(other.stageChangeInt64(binding, 0, 1));
                            return null;
                        });
                        start.countDown(); left.get(5, java.util.concurrent.TimeUnit.SECONDS); right.get(5, java.util.concurrent.TimeUnit.SECONDS);
                    }
                    try (var table = binding.getStagingTable()) {
                        assertEquals(30, table.getInt64(0));
                        workers.submit(() -> assertThrows(IllegalStateException.class, () -> table.getInt64(0))).get(5, java.util.concurrent.TimeUnit.SECONDS);
                    }
                    workers.submit(() -> assertThrows(IllegalStateException.class, plainContext::sync)).get(5, java.util.concurrent.TimeUnit.SECONDS);
                    assertEquals("owner turn failure", assertThrows(IllegalStateException.class, () -> context.withOwnerTurn(() -> {
                        throw new IllegalStateException("owner turn failure");
                    })).getMessage());
                    assertTrue(view.attachDOMDataContext(context, 0));
                    load(renderer, view, "<body><p id='worker'>{{worker.counter}}</p></body>");
                    workers.submit(context::sync).get(5, java.util.concurrent.TimeUnit.SECONDS); paint(renderer, view);
                    try (var document = view.domDocument(); var text = document.getElementById("worker")) { assertEquals("30", text.getTextContent()); }
                    view.detachDOMDataContext(context);
                    try (var temporaryView = renderer.createView(100, 50, new UltralightViewConfigBuilder().enableJavascript(false).build())) {
                        assertTrue(temporaryView.attachDOMDataContext(context, 0));
                        workers.submit(() -> assertThrows(IllegalStateException.class, context::acquirePublished)).get(5, java.util.concurrent.TimeUnit.SECONDS);
                        temporaryView.close(); // acquisition is legal only after native detach completes
                        workers.submit(context::acquirePublished).get(5, java.util.concurrent.TimeUnit.SECONDS);
                    }
                    try (var alias = context.borrow()) {
                        workers.submit(alias::acquirePublished).get(5, java.util.concurrent.TimeUnit.SECONDS);
                        try (var table = context.getPublishedTable("worker")) {
                            assertEquals(30, table.getInt64(0));
                            workers.submit(alias::acquirePublished).get(5, java.util.concurrent.TimeUnit.SECONDS);
                            assertThrows(IllegalStateException.class, () -> table.getInt64(0));
                        }
                    }
                    workers.submit(binding::close).get(5, java.util.concurrent.TimeUnit.SECONDS);
                }
            }
            try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(false).build()); var triggers = view.createDOMTriggers()) {
                AtomicInteger ready = new AtomicInteger();
                AtomicReference<DomTriggersInjectionRequest> request = new AtomicReference<>();
                triggers.onDOMReady(document -> ready.incrementAndGet());
                view.setDOMTriggersInjectionFilter(value -> { request.set(value); return false; });
                assertTrue(view.attachDOMTriggers(triggers, 0));
                load(renderer, view, "<body>Filter denied</body>"); paint(renderer, view);
                assertEquals(0, ready.get()); assertTrue(request.get().mainFrame()); assertTrue(request.get().rulesAllow());
                assertEquals("file://", request.get().origin());
                assertTrue(request.get().triggers().isClosed());
                assertThrows(IllegalStateException.class, request.get().triggers()::retain);
                view.setDOMTriggersInjectionFilter(value -> { request.set(value); return true; });
                assertTrue(view.attachDOMTriggers(triggers, 0, "https://example.com"));
                paint(renderer, view); int before = ready.get();
                load(renderer, view, "<body>Filter overrides origin rules</body>"); paint(renderer, view);
                assertEquals(before + 1, ready.get()); assertFalse(request.get().rulesAllow());
                view.setDOMTriggersInjectionFilter(value -> { throw new IllegalStateException("injection filter failure"); });
                assertEquals("injection filter failure", assertThrows(IllegalStateException.class, () -> load(renderer, view, "<body>Fail</body>")).getMessage());
                view.setDOMTriggersInjectionFilter(value -> { view.setDOMTriggersInjectionFilter(null); return true; });
                before = ready.get(); load(renderer, view, "<body>Remove filter inside callback</body>"); paint(renderer, view);
                assertEquals(before + 1, ready.get());
                before = ready.get(); load(renderer, view, "<body>Origin rules apply again</body>"); paint(renderer, view);
                assertEquals(before, ready.get()); view.detachDOMTriggers(triggers);
            }
            verifyRendererTaskClose(renderer);
            assertFalse(threads.requests.isEmpty());
            for (var request : threads.requests) {
                assertFalse(request.isActive()); assertNotNull(request.type()); assertNotNull(request.createdThread());
                assertTrue(request.createdThread().id() > 0 && request.createdThread().id() <= 0xffff_ffffL);
                assertNotEquals(0, request.createdThread().handle());
                assertThrows(IllegalStateException.class, request::startNativeThread);
            }
        }
    }

    private static java.lang.ref.WeakReference<Object> queuedRendererPayload(UltralightRenderer renderer, AtomicInteger ran) {
        Object payload = new Object();
        renderer.postDelayedTask(60_000, () -> { payload.hashCode(); ran.incrementAndGet(); });
        return new java.lang.ref.WeakReference<>(payload);
    }

    private static void verifyRendererTaskClose(UltralightRenderer renderer) throws Exception {
        Thread owner = Thread.currentThread();
        AtomicInteger protectedHolderClosed = new AtomicInteger();
        AtomicReference<Thread> protectedHolderThread = new AtomicReference<>();
        DomJSProtectedInstance survivingInstance;
        try (var view = renderer.createView(100, 80, new UltralightViewConfigBuilder().enableJavascript(true).build());
             var definition = view.createJSClass("AfterRenderer")) {
            load(renderer, view, "<body>Protected teardown</body>");
            try (var context = view.jsContext(); var object = context.createObjectWithClassHolder(definition, 9001,
                    () -> { protectedHolderThread.set(Thread.currentThread()); protectedHolderClosed.incrementAndGet(); })) {
                assertTrue(object.holderTaken()); survivingInstance = object.value().protectInstance(definition);
                assertNotNull(survivingInstance);
            }
        }
        var workerStarted = new java.util.concurrent.CountDownLatch(1);
        var workerReleased = new java.util.concurrent.CountDownLatch(1);
        AtomicInteger teardownCompletion = new AtomicInteger();
        try (var view = renderer.createView(100, 80, new UltralightViewConfigBuilder().enableJavascript(true).build())) {
            load(renderer, view, "<body>Worker teardown</body>");
            try (var context = view.jsContext()) {
                context.runOnWorker(() -> {
                    workerStarted.countDown();
                    try { if (!workerReleased.await(5, java.util.concurrent.TimeUnit.SECONDS)) throw new IllegalStateException("Teardown worker timed out"); }
                    catch (InterruptedException problem) { throw new RuntimeException(problem); }
                }, () -> { assertSame(owner, Thread.currentThread()); teardownCompletion.incrementAndGet(); });
                assertTrue(workerStarted.await(5, java.util.concurrent.TimeUnit.SECONDS));
            }
        }
        AtomicReference<Throwable> releaseFailure = new AtomicReference<>();
        Thread releaser = new Thread(() -> {
            long deadline = System.nanoTime() + 5_000_000_000L;
            try {
                while (System.nanoTime() < deadline) {
                    try { renderer.postTask(() -> {}); }
                    catch (IllegalStateException expected) {
                        if (!"Renderer is closed".equals(expected.getMessage())) throw expected;
                        return;
                    }
                    Thread.sleep(1);
                }
                throw new IllegalStateException("Renderer did not close while worker was running");
            } catch (Throwable problem) { releaseFailure.set(problem); }
            finally { workerReleased.countDown(); }
        });
        releaser.start();
        AtomicInteger ran = new AtomicInteger();
        var payload = queuedRendererPayload(renderer, ran); assertNotNull(payload.get());
        var started = new java.util.concurrent.CountDownLatch(1);
        var closed = new java.util.concurrent.CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        AtomicInteger rejected = new AtomicInteger();
        Thread poster = new Thread(() -> {
            try {
                renderer.postTask(ran::incrementAndGet); started.countDown();
                for (int i = 0; i < 100; i++) renderer.postTask(ran::incrementAndGet);
                if (!closed.await(5, java.util.concurrent.TimeUnit.SECONDS)) throw new IllegalStateException("Renderer close timed out");
                renderer.postTask(ran::incrementAndGet);
            } catch (IllegalStateException expected) {
                if ("Renderer is closed".equals(expected.getMessage())) rejected.incrementAndGet(); else failure.set(expected);
            }
            catch (Throwable problem) { failure.set(problem); }
            finally { started.countDown(); }
        });
        poster.start(); assertTrue(started.await(5, java.util.concurrent.TimeUnit.SECONDS));
        renderer.close(); closed.countDown(); poster.join(5000);
        assertEquals(0, protectedHolderClosed.get());
        Thread unprotect = new Thread(survivingInstance::close); unprotect.start(); unprotect.join(5000);
        assertFalse(unprotect.isAlive()); assertTrue(survivingInstance.isClosed());
        assertEquals(1, protectedHolderClosed.get()); assertSame(unprotect, protectedHolderThread.get());
        releaser.join(5000); assertFalse(releaser.isAlive()); assertNull(releaseFailure.get()); assertEquals(1, teardownCompletion.get());
        assertFalse(poster.isAlive()); assertNull(failure.get()); assertEquals(1, rejected.get()); assertEquals(0, ran.get());
        assertThrows(IllegalStateException.class, () -> renderer.postTask(() -> {}));
        assertThrows(IllegalStateException.class, () -> renderer.postDelayedTask(0, () -> {}));
        for (int attempt = 0; attempt < 20 && payload.get() != null; attempt++) { System.gc(); Thread.sleep(10); }
        assertNull(payload.get(), "Renderer destruction must release the queued Runnable payload");
    }

    private static void verifyScriptAPIEvents(UltralightRenderer renderer) throws Exception {
        Thread owner = Thread.currentThread();
        try (var first = renderer.createView(120, 80, new UltralightViewConfigBuilder().enableJavascript(true).build());
             var second = renderer.createView(120, 80, new UltralightViewConfigBuilder().enableJavascript(true).build());
             var api = first.createJSAPI("events")) {
            assertTrue(first.attachJSAPI(api, 0)); assertTrue(second.attachJSAPI(api, 0));
            load(renderer, first, "<title>First 🐎</title><body>First</body>"); load(renderer, second, "<title>Second 🐎</title><body>Second</body>");
            String listeners = "window.received=[];events.on('binary',(name,bytes,missing)=>received.push([name,Array.from(new Uint8Array(bytes)),typeof missing]));events.on('empty',(...args)=>received.push(args));";
            first.evaluateScript(listeners); second.evaluateScript(listeners);
            AtomicInteger factories = new AtomicInteger();
            AtomicReference<DomJSContext> escaped = new AtomicReference<>();
            var consumed = new java.util.ArrayList<DomJSValue>();
            AtomicReference<Throwable> failure = new AtomicReference<>();
            Thread producer = new Thread(() -> {
                try {
                    api.emitEvent("binary", c -> {
                        assertSame(owner, Thread.currentThread()); escaped.set(c); factories.incrementAndGet();
                        var name = c.evaluate("document.title", "event.js"); var bytes = c.createArrayBuffer(new byte[]{1,2,(byte)255});
                        consumed.add(name); consumed.add(bytes); return new DomJSValue[]{name,bytes,null};
                    });
                    api.emitEventJSON("empty", null);
                } catch (Throwable problem) { failure.set(problem); }
            });
            producer.start(); producer.join(5000); assertFalse(producer.isAlive()); assertNull(failure.get());
            assertEquals(0, factories.get()); awaitCallback(renderer, () -> {
                try { return factories.get() == 2
                        && "2".equals(first.evaluateScript("String(received.length)"))
                        && "2".equals(second.evaluateScript("String(received.length)")); }
                catch (Exception problem) { throw new AssertionError(problem); }
            });
            assertEquals("[[\"First 🐎\",[1,2,255],\"undefined\"],[]]", first.evaluateScript("JSON.stringify(received)"));
            assertEquals("[[\"Second 🐎\",[1,2,255],\"undefined\"],[]]", second.evaluateScript("JSON.stringify(received)"));
            for (var value : consumed) assertTrue(value.isClosed());
            assertThrows(IllegalStateException.class, () -> escaped.get().isAlive());
            AtomicReference<DomJSValue[]> overflow = new AtomicReference<>();
            api.emitEvent("empty", c -> { var values = new DomJSValue[17]; for (int i=0;i<values.length;i++) values[i]=c.createValueNumber(i); overflow.set(values); return values; });
            assertEquals("Too many event arguments", assertThrows(IllegalArgumentException.class, renderer::update).getMessage());
            for (var value : overflow.get()) assertTrue(value.isClosed());
            api.emitEvent("empty", c -> { throw new IllegalStateException("Event factory failure"); });
            assertEquals("Event factory failure", assertThrows(IllegalStateException.class, renderer::update).getMessage());
            first.detachJSAPI(api); second.detachJSAPI(api);
            api.emitEvent("binary", c -> { fail("Detached event must not build arguments"); return null; }); renderer.update();
        }
    }

    private static final class ThreadFactoryProbe implements net.gamatron.ujr.api.thread.UltralightThreadFactory {
        final java.util.List<net.gamatron.ujr.api.thread.UlThreadRequest> requests = new java.util.concurrent.CopyOnWriteArrayList<>();
        final java.util.concurrent.atomic.AtomicBoolean checkForeign = new java.util.concurrent.atomic.AtomicBoolean(true);
        final java.util.concurrent.atomic.AtomicBoolean failWorkerAfterStart = new java.util.concurrent.atomic.AtomicBoolean();
        final java.util.concurrent.atomic.AtomicInteger postStartFailures = new java.util.concurrent.atomic.AtomicInteger();
        final IllegalStateException marker = new IllegalStateException("Thread factory failure after start");
        final UltralightPlatform platform; final UltralightJava runtime;
        ThreadFactoryProbe(UltralightPlatform platform, UltralightJava runtime) { this.platform = platform; this.runtime = runtime; }
        @Override public void createThread(net.gamatron.ujr.api.thread.UlThreadRequest request) {
            assertTrue(request.isActive()); assertNotNull(request.type()); assertNull(request.createdThread());
            assertThrows(IllegalStateException.class, runtime::close);
            assertThrows(IllegalStateException.class, () -> platform.setThreadFactory(null));
            assertThrows(IllegalArgumentException.class, () -> request.startNativeThread("bad\0name"));
            if (checkForeign.compareAndSet(true, false)) {
                AtomicReference<Throwable> result = new AtomicReference<>();
                Thread foreign = new Thread(() -> { try { request.startNativeThread(); } catch (Throwable error) { result.set(error); } });
                foreign.setDaemon(true); foreign.start();
                try { foreign.join(2000); } catch (InterruptedException error) { Thread.currentThread().interrupt(); throw new RuntimeException(error); }
                assertFalse(foreign.isAlive()); assertInstanceOf(IllegalStateException.class, result.get());
            }
            var created = request.startNativeThread("SDK 🐎 " + request.type());
            assertSame(created, request.createdThread()); assertNotEquals(0, created.handle());
            assertThrows(IllegalStateException.class, request::startNativeThread);
            requests.add(request);
            if (request.type() == net.gamatron.ujr.api.thread.UlThreadType.JAVASCRIPT && failWorkerAfterStart.compareAndSet(true, false)) {
                postStartFailures.incrementAndGet(); throw marker;
            }
        }
    }

    private static void verifyThreadFactoryWorker(UltralightRenderer renderer, ThreadFactoryProbe threads) throws Exception {
        try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(true).build())) {
            view.loadHTML("<!doctype html><body>Worker factory test</body>");
            for (int i = 0; i < 100; i++) { renderer.update(); Thread.sleep(1); }
            threads.failWorkerAfterStart.set(true); boolean observed = false;
            try {
                view.evaluateScript("window.workerResult=null; window.worker=new Worker(URL.createObjectURL(new Blob(['postMessage(42)'],{type:'application/javascript'}))); worker.onmessage=e=>{workerResult=e.data;worker.terminate()};");
            } catch (IllegalStateException error) { assertSame(threads.marker, error); observed = true; }
            boolean completed = false;
            for (int i = 0; i < 1000; i++) {
                try { renderer.update(); if ("42".equals(view.evaluateScript("String(window.workerResult)"))) { completed = true; break; } }
                catch (IllegalStateException error) { assertSame(threads.marker, error); observed = true; }
                Thread.sleep(1);
            }
            assertEquals(1, threads.postStartFailures.get(), "SDK worker must use the installed factory");
            assertTrue(observed, "original Java factory failure must reach JNI boundary");
            assertTrue(completed, "a started thread remains valid after its factory callback throws");
            assertFalse(threads.failWorkerAfterStart.get());
        }
    }

    private static net.gamatron.ujr.api.audio.UltralightAudioOutput emptyAudioOutput() {
        return new net.gamatron.ujr.api.audio.UltralightAudioOutput() {
            public void createStream(long id, net.gamatron.ujr.api.audio.UlAudioFormat format) {}
            public void pushSamples(long id, float[] samples, long frames) {}
            public void setVolume(long id, float volume) {} public void setPaused(long id, boolean paused) {}
            public void flush(long id) {} public void stop(long id) {} public void destroyStream(long id) {}
        };
    }

    private static void verifyAudioRestrictions(UltralightPlatform platform) {
        assertNull(platform.audioOutput());
        assertThrows(UnsupportedOperationException.class, () -> platform.setAudioOutput(emptyAudioOutput()));
        assertNull(platform.audioOutput()); platform.setAudioOutput(null);
        assertThrows(IllegalArgumentException.class, () -> new net.gamatron.ujr.api.audio.UlAudioFormat(0, 48000));
        assertThrows(IllegalArgumentException.class, () -> new net.gamatron.ujr.api.audio.UlAudioFormat(2, -1));
        assertThrows(IllegalArgumentException.class, () -> new net.gamatron.ujr.api.audio.UlAudioFormat(0x1_0000_0000L, 48000));
        assertEquals(0xffff_ffffL, new net.gamatron.ujr.api.audio.UlAudioFormat(2, 0xffff_ffffL).sampleRate());
    }

    private static void verifyAudioAdapter(UltralightJava runtime, UltralightPlatform platform, UltralightRenderer renderer) throws Exception {
        verifyAudioRestrictions(platform);
        // Java bridge contract harness; actual media decoding/native audio delivery requires Pro.
        final long id = 0xffff_ffffL;
        var marker = new IllegalArgumentException("Audio callback marker");
        class Probe implements net.gamatron.ujr.api.audio.UltralightAudioOutput {
            java.util.concurrent.CountDownLatch entered, release;
            final java.util.List<String> events = new java.util.concurrent.CopyOnWriteArrayList<>();
            volatile float[] retained;
            volatile boolean cancelled, paused;
            void prepare() { entered = new java.util.concurrent.CountDownLatch(1); release = new java.util.concurrent.CountDownLatch(1); cancelled = false; }
            void check(long stream) {
                assertEquals(id, stream);
                assertThrows(IllegalStateException.class, net.gamatron.ujr.core.util.RendererCallbackScope::checkCanDestroy);
            }
            public void createStream(long stream, net.gamatron.ujr.api.audio.UlAudioFormat format) {
                check(stream); assertEquals(new net.gamatron.ujr.api.audio.UlAudioFormat(2, 44100), format); events.add("create");
                assertThrows(IllegalStateException.class, renderer::close);
                assertThrows(IllegalStateException.class, runtime::close);
                assertThrows(IllegalStateException.class, () -> platform.setAudioOutput(null));
            }
            public void pushSamples(long stream, float[] samples, long frames) {
                check(stream); assertEquals(2, frames); assertArrayEquals(new float[]{-1, -.5f, .25f, 1}, samples);
                retained = samples; events.add("push"); entered.countDown();
                try { assertTrue(release.await(3, java.util.concurrent.TimeUnit.SECONDS), "flush/stop must unblock push"); }
                catch (InterruptedException error) { Thread.currentThread().interrupt(); throw new RuntimeException(error); }
                assertTrue(cancelled); events.add("push-return");
            }
            public void setVolume(long stream, float volume) { check(stream); if (volume < 0) throw marker; assertEquals(.5f, volume); events.add("volume"); }
            public void setPaused(long stream, boolean value) { check(stream); paused = value; events.add("pause"); }
            public void flush(long stream) { check(stream); cancelled = true; events.add("flush"); release.countDown(); }
            public void stop(long stream) { check(stream); cancelled = true; events.add("stop"); release.countDown(); }
            public void destroyStream(long stream) { check(stream); events.add("destroy"); }
            public long getPlaybackPosition(long stream) { check(stream); events.add("position"); return Long.MIN_VALUE; }
            public net.gamatron.ujr.api.audio.UlAudioFormat preferredOutputFormat() {
                assertThrows(IllegalStateException.class, net.gamatron.ujr.core.util.RendererCallbackScope::checkCanDestroy);
                events.add("preferred"); return new net.gamatron.ujr.api.audio.UlAudioFormat(6, 96000);
            }
        }
        var target = new Probe(); var adapter = new net.gamatron.ujr.platform.jni.wrapper.audio.JNIUlAudioOutput(target);
        adapter.createStream(id, 2, 44100); adapter.setVolume(id, .5f); adapter.setPaused(id, true);
        assertTrue(target.paused); assertEquals(Long.MIN_VALUE, adapter.getPlaybackPosition(id));
        assertArrayEquals(new long[]{6, 96000}, adapter.preferredOutputFormat());
        for (boolean stop : new boolean[]{false, true}) {
            target.prepare(); AtomicReference<Throwable> failure = new AtomicReference<>();
            Thread push = new Thread(() -> { try { adapter.pushSamples(id, new float[]{-1, -.5f, .25f, 1}, 2); } catch (Throwable error) { failure.set(error); } });
            push.setDaemon(true); push.start(); assertTrue(target.entered.await(2, java.util.concurrent.TimeUnit.SECONDS));
            Thread control = new Thread(() -> { try { if (stop) adapter.stop(id); else adapter.flush(id); } catch (Throwable error) { failure.set(error); } });
            control.setDaemon(true); control.start(); control.join(2000); push.join(2000);
            assertFalse(control.isAlive()); assertFalse(push.isAlive()); assertNull(failure.get());
            assertArrayEquals(new float[]{-1, -.5f, .25f, 1}, target.retained); assertTrue(target.paused);
        }
        adapter.destroyStream(id); assertTrue(target.events.containsAll(java.util.List.of("create", "push", "volume", "pause", "flush", "stop", "destroy", "position", "preferred")));
        assertSame(marker, assertThrows(IllegalArgumentException.class, () -> adapter.setVolume(id, -1)));
        net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy(); renderer.update(); platform.setAudioOutput(null);
        var defaults = emptyAudioOutput(); var defaultAdapter = new net.gamatron.ujr.platform.jni.wrapper.audio.JNIUlAudioOutput(defaults);
        assertEquals(0, defaultAdapter.getPlaybackPosition(id)); assertArrayEquals(new long[]{2, 48000}, defaultAdapter.preferredOutputFormat());
        java.lang.ref.Reference.reachabilityFence(defaults);
    }

    private static net.gamatron.ujr.api.profiler.UltralightProfiler emptyProfiler() {
        return new net.gamatron.ujr.api.profiler.UltralightProfiler() {
            public void beginScope(String name) {} public void endScope() {}
            public void emitEvent(String name, String detail) {} public void emitCounter(String name, long value) {}
            public long beginEvent(String name, String detail) { return 1; } public void endEvent(long id) {}
        };
    }

    private static void verifyProfilerRestrictions(UltralightPlatform platform) {
        assertNull(platform.profiler()); assertNull(platform.perfettoProfilerPath());
        assertThrows(UnsupportedOperationException.class, () -> platform.setProfiler(emptyProfiler()));
        assertThrows(UnsupportedOperationException.class, () -> platform.setPerfettoProfiler("build/unavailable.perfetto-trace"));
        assertThrows(NullPointerException.class, () -> platform.setPerfettoProfiler(null));
        assertThrows(IllegalArgumentException.class, () -> platform.setPerfettoProfiler(""));
        assertThrows(IllegalArgumentException.class, () -> platform.setPerfettoProfiler("bad\0path"));
        platform.setProfiler(null); assertNull(platform.profiler()); assertNull(platform.perfettoProfilerPath());
    }

    private static void verifyProfilerAdapter(UltralightJava runtime, UltralightPlatform platform, UltralightRenderer renderer) throws Exception {
        verifyProfilerRestrictions(platform);
        // Java callback contract/concurrency harness; native SDK profiling requires Pro.
        var calls = new java.util.concurrent.ConcurrentHashMap<String, AtomicInteger>();
        var stacks = ThreadLocal.withInitial(java.util.ArrayDeque<String>::new);
        var spans = new java.util.concurrent.ConcurrentHashMap<Long, String>();
        var ids = new java.util.concurrent.atomic.AtomicLong(Long.MIN_VALUE);
        var marker = new IllegalArgumentException("Profiler callback marker");
        var target = new net.gamatron.ujr.api.profiler.UltralightProfiler() {
            private void seen(String name) {
                assertThrows(IllegalStateException.class, net.gamatron.ujr.core.util.RendererCallbackScope::checkCanDestroy);
                calls.computeIfAbsent(name, ignored -> new AtomicInteger()).incrementAndGet();
            }
            public void beginScope(String name) { seen("beginScope"); assertEquals("Scope 🐎", name); stacks.get().push(name); }
            public void endScope() { seen("endScope"); assertEquals("Scope 🐎", stacks.get().pop()); }
            public void beginFrame(long id) { seen("beginFrame"); assertEquals(Long.MIN_VALUE, id); }
            public void endFrame() { seen("endFrame"); }
            public void emitEvent(String name, String detail) { seen("emitEvent"); assertEquals("Event ž", name); assertNull(detail); }
            public void emitCounter(String name, long value) { seen("emitCounter"); assertEquals("Counter", name); assertEquals(Long.MIN_VALUE, value); }
            public long beginEvent(String name, String detail) {
                seen("beginEvent"); assertEquals("Async", name);
                if ("fail".equals(detail)) {
                    assertThrows(IllegalStateException.class, renderer::close);
                    assertThrows(IllegalStateException.class, runtime::close);
                    assertThrows(IllegalStateException.class, () -> platform.setProfiler(null));
                    assertThrows(IllegalStateException.class, () -> platform.setPerfettoProfiler("blocked.perfetto-trace"));
                    throw marker;
                }
                assertEquals("Detail 😀", detail); long id = ids.getAndIncrement(); spans.put(id, detail); return id;
            }
            public void endEvent(long id) { seen("endEvent"); assertTrue(id < 0); assertEquals("Detail 😀", spans.remove(id)); }
        };
        var adapter = new net.gamatron.ujr.platform.jni.wrapper.profiler.JNIUlProfiler(target);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Runnable work = () -> {
            try {
                for (int i = 0; i < 64; i++) {
                    adapter.beginScope("Scope 🐎"); adapter.beginFrame(Long.MIN_VALUE);
                    adapter.emitEvent("Event ž", null); adapter.emitCounter("Counter", Long.MIN_VALUE);
                    long id = adapter.beginEvent("Async", "Detail 😀"); adapter.endEvent(id);
                    adapter.endFrame(); adapter.endScope();
                }
                assertTrue(stacks.get().isEmpty()); net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy();
            } catch (Throwable error) { failure.compareAndSet(null, error); }
        };
        Thread one = new Thread(work), two = new Thread(work); one.start(); two.start(); one.join(); two.join();
        assertNull(failure.get()); assertTrue(spans.isEmpty()); assertEquals(8, calls.size());
        calls.values().forEach(count -> assertEquals(128, count.get()));
        assertSame(marker, assertThrows(IllegalArgumentException.class, () -> adapter.beginEvent("Async", "fail")));
        net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy();
        renderer.update(); platform.setProfiler(null);
    }

    private static void verifyGCListenerAdapter(UltralightJava runtime, UltralightRenderer renderer) throws Exception {
        assertNull(renderer.gcListener());
        assertThrows(UnsupportedOperationException.class, () -> renderer.setGCListener(new net.gamatron.ujr.api.listener.UltralightGCListener() {}));
        assertNull(renderer.gcListener()); renderer.setGCListener(null);
        assertThrows(UnsupportedOperationException.class, renderer::gcStatus);
        // Java adapter contract harness; Free SDK cannot deliver actual GCListener callbacks.
        var field = UltralightRenderer.class.getDeclaredField("renderer"); field.setAccessible(true);
        var backend = (net.gamatron.ujr.platform.jni.impl.JNIUlRenderer)field.get(renderer);
        var seen = new java.util.ArrayList<String>();
        var marker = new IllegalStateException("GC callback failure");
        var listener = new net.gamatron.ujr.api.listener.UltralightGCListener() {
            private void verify(net.gamatron.ujr.api.listener.UltralightGCInfo info) {
                assertEquals(.75, info.pressure()); assertEquals(123.5, info.timeSinceLastCollectMillis());
                assertEquals(-1L, info.heapBytes());
                assertThrows(IllegalStateException.class, renderer::close);
                assertThrows(IllegalStateException.class, runtime::close);
                assertThrows(IllegalStateException.class, () -> renderer.setGCListener(null));
            }
            @Override public boolean onRequestGC(net.gamatron.ujr.api.listener.UltralightGCInfo info, net.gamatron.ujr.api.config.UlCodeDropMode mode) {
                verify(info); assertEquals(net.gamatron.ujr.api.config.UlCodeDropMode.LINKED, mode); seen.add("request"); return false;
            }
            @Override public void onPressureChanged(net.gamatron.ujr.api.listener.UltralightGCInfo info) {
                verify(info); seen.add("pressure"); throw marker;
            }
            @Override public void onCollectComplete(net.gamatron.ujr.api.listener.UltralightGCInfo info, net.gamatron.ujr.api.config.UlCodeDropMode mode, double duration, long reclaimed) {
                verify(info); assertEquals(net.gamatron.ujr.api.config.UlCodeDropMode.ALL, mode);
                assertEquals(4.25, duration); assertEquals(Long.MIN_VALUE, reclaimed); seen.add("complete");
            }
        };
        var adapter = new net.gamatron.ujr.platform.jni.wrapper.listener.JNIUlGCListener(backend, listener);
        assertFalse(adapter.onRequestGC(.75, 123.5, -1L, 1));
        assertSame(marker, assertThrows(IllegalStateException.class, () -> adapter.onPressureChanged(.75, 123.5, -1L)));
        net.gamatron.ujr.core.util.RendererCallbackScope.checkCanDestroy();
        adapter.onCollectComplete(.75, 123.5, -1L, 2, 4.25, Long.MIN_VALUE);
        assertEquals(java.util.List.of("request", "pressure", "complete"), seen);
        renderer.update(); renderer.setGCListener(null);
    }

    private static void verifyURLs() throws Exception {
        try (var url = net.gamatron.ujr.api.url.UltralightURL.parse("HTTPS://User:pass@EXAMPLE.COM:443/a/../b?x=one&x=two#fragment");
             var copy = url.copy(); var relative = url.resolve("../c?q=value#new")) {
            assertTrue(url.isValid()); assertFalse(url.isEmpty());
            assertEquals("https://User:pass@example.com/b?x=one&x=two#fragment", url.getString());
            assertEquals("https://example.com", url.getOrigin());
            assertEquals("https", url.getScheme()); assertEquals("example.com", url.getHost());
            assertEquals("example.com", url.getHostWithPort()); assertFalse(url.hasPort()); assertEquals(0, url.getPort());
            assertEquals("User", url.getUsername()); assertEquals("pass", url.getPassword());
            assertEquals("/b", url.getPath()); assertEquals("x=one&x=two", url.getQuery());
            assertEquals("fragment", url.getFragment()); assertTrue(url.hasQueryParameter("x"));
            assertEquals("one", url.getQueryParameter("x")); assertFalse(url.hasQueryParameter("missing"));
            assertEquals("", url.getQueryParameter("missing")); assertTrue(url.sameAddress(copy));
            assertEquals("https://User:pass@example.com/c?q=value#new", relative.getString());
            url.appendQueryParameter("ž /+", "😀 &\0tail");
            assertEquals("😀 &\0tail", url.getQueryParameter("ž /+"));
            assertFalse(url.sameAddress(copy)); assertEquals("x=one&x=two", copy.getQuery());
            url.setPort(65535); assertTrue(url.hasPort()); assertEquals(65535, url.getPort());
            assertEquals("example.com:65535", url.getHostWithPort()); url.clearPort(); assertFalse(url.hasPort());
            assertThrows(IllegalArgumentException.class, () -> url.setPort(-1));
            assertThrows(IllegalArgumentException.class, () -> url.setPort(65536));
            assertFalse(url.setScheme("1bad")); assertEquals("https", url.getScheme());
            assertTrue(url.setScheme("http")); url.setHost("other.example");
            url.setUsername("user name"); url.setPassword("secret /+");
            assertEquals("user name", url.getUsername()); assertEquals("secret /+", url.getPassword());
            url.setPath("/changed"); url.setQuery("z=3"); url.setFragment("last");
            assertEquals("/changed", url.getPath()); assertEquals("z=3", url.getQuery());
            assertEquals("last", url.getFragment()); assertEquals("http://other.example", url.getOrigin());
            assertThrows(NullPointerException.class, () -> url.sameAddress(null));
            assertThrows(NullPointerException.class, () -> url.setPath(null));
            assertThrows(IllegalArgumentException.class, () -> url.appendQueryParameter("key", "nul\0"));
            AtomicReference<Throwable> error = new AtomicReference<>();
            Thread thread = new Thread(() -> { try { url.getString(); } catch (Throwable failure) { error.set(failure); } });
            thread.start(); thread.join(); assertInstanceOf(IllegalStateException.class, error.get());
            copy.close(); assertThrows(IllegalStateException.class, () -> url.sameAddress(copy));
        }
        try (var invalid = net.gamatron.ujr.api.url.UltralightURL.parse("not an absolute URL");
             var empty = net.gamatron.ujr.api.url.UltralightURL.parse("")) {
            assertFalse(invalid.isValid()); assertFalse(empty.isValid()); assertTrue(empty.isEmpty());
        }
        String text = "Příliš 😀 /+&\0tail";
        assertThrows(IllegalArgumentException.class, () -> net.gamatron.ujr.api.url.UltralightURL.encodeComponent("nul\0"));
        String encoded = net.gamatron.ujr.api.url.UltralightURL.encodeComponent(text);
        assertTrue(encoded.contains("%F0%9F%98%80"));
        assertEquals(text, net.gamatron.ujr.api.url.UltralightURL.decodeComponent(encoded));
        assertEquals("%zz%", net.gamatron.ujr.api.url.UltralightURL.decodeComponent("%zz%"));
        assertThrows(NullPointerException.class, () -> net.gamatron.ujr.api.url.UltralightURL.parse(null));
        assertThrows(NullPointerException.class, () -> net.gamatron.ujr.api.url.UltralightURL.encodeComponent(null));
        try (var idn = net.gamatron.ujr.api.url.UltralightURL.parse("https://bücher.example/žluťoučký")) {
            assertEquals("xn--bcher-kva.example", idn.getHost());
            assertTrue(idn.getPath().contains("%C5%BE"));
        }
        String file = Path.of("build", "URL test žluťoučký 😀.html").toAbsolutePath().toString();
        try (var address = net.gamatron.ujr.api.url.UltralightURL.fromFilePath(file)) {
            assertTrue(address.isValid()); assertEquals("file", address.getScheme());
            assertEquals(Path.of(file), Path.of(address.getFilePath()));
        }
        try (var opaque = net.gamatron.ujr.api.url.UltralightURL.parse("data:text/plain,hello")) {
            assertEquals("null", opaque.getOrigin()); assertEquals("", opaque.getHost());
        }
        var closed = net.gamatron.ujr.api.url.UltralightURL.parse("https://example.com");
        closed.close(); closed.close(); assertTrue(closed.isClosed());
        assertThrows(IllegalStateException.class, closed::getString);
    }

    private static void verifyColorHelpers() {
        var red = DomColor.parse("red"); assertTrue(red.isSet()); assertFalse(red.isInvalid());
        assertEquals(1, red.r()); assertEquals(0, red.g()); assertEquals(0, red.b()); assertEquals(1, red.a()); assertEquals(0, red.space());
        assertEquals("#ff0000", red.toHexString());
        assertEquals("#00ff0080", DomColor.parse("rgb(0 255 0 / 50%)").toHexString());
        assertEquals("#00ff00", DomColor.parse("hsl(120 100% 50%)").toHexString());
        assertEquals("#00000000", DomColor.parse("transparent").toHexString()); assertTrue(DomColor.parse("transparent").isSet());
        assertEquals("", DomColor.unset().toHexString());
        var invalid = DomColor.parse("not-a-color"); assertTrue(invalid.isInvalid()); assertFalse(invalid.isSet()); assertEquals("", invalid.toHexString());
        assertTrue(DomColor.parse(null).isInvalid()); assertThrows(IllegalArgumentException.class, () -> DomColor.parse("red\0blue"));
        var wide = DomColor.parse("color(display-p3 0.4 0.3 0.2)"); assertTrue(wide.isSet()); assertFalse(wide.isInvalid()); assertEquals(0, wide.space());
        var original = DomColor.rgba(.125f, .3f, .9f, .7f); var rounded = DomColor.parse(original.toHexString());
        assertEquals(original.r(), rounded.r(), 1.0/255); assertEquals(original.g(), rounded.g(), 1.0/255);
        assertEquals(original.b(), rounded.b(), 1.0/255); assertEquals(original.a(), rounded.a(), 1.0/255);
    }

    private static void verifyDownloads(UltralightRenderer renderer) throws Exception {
        byte[] payload = new byte[32768]; for (int i = 0; i < payload.length; i++) payload[i] = (byte)(i * 37);
        var releaseSlow = new java.util.concurrent.CountDownLatch(1);
        var server = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/file", exchange -> {
            try {
                exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"binary.dat\"");
                exchange.getResponseHeaders().set("Content-Type", "application/octet-stream"); exchange.sendResponseHeaders(200, payload.length);
                exchange.getResponseBody().write(payload);
            } finally { exchange.close(); }
        });
        server.createContext("/slow", exchange -> {
            try {
                exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"slow.dat\"");
                exchange.getResponseHeaders().set("Content-Type", "application/octet-stream"); exchange.sendResponseHeaders(200, payload.length);
                exchange.getResponseBody().write(payload, 0, 4096); exchange.getResponseBody().flush();
                if (!releaseSlow.await(5, java.util.concurrent.TimeUnit.SECONDS)) throw new java.io.IOException("Slow download release timed out");
                exchange.getResponseBody().write(payload, 4096, payload.length - 4096);
            } catch (InterruptedException problem) { Thread.currentThread().interrupt(); }
              catch (java.io.IOException canceled) { /* CancelDownload may close the connection. */ }
            finally { exchange.close(); }
        });
        server.start(); String base = "http://127.0.0.1:" + server.getAddress().getPort();
        var ids = new java.util.concurrent.atomic.AtomicLong(0x8000_0000L);
        try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(true).build())) {
            assertNull(view.downloadListener()); assertNull(view.networkListener());
            assertThrows(UnsupportedOperationException.class, () -> view.setNetworkListener((caller, request) -> true));
            assertNull(view.networkListener()); view.setNetworkListener(null);
            assertThrows(net.gamatron.ujr.platform.jni.exception.CPPException.class, () -> view.cancelDownload(-1));
            assertThrows(net.gamatron.ujr.platform.jni.exception.CPPException.class, () -> view.cancelDownload(0x1_0000_0000L));
            var completed = new DownloadProbe(view, ids); view.setDownloadListener(completed); assertSame(completed, view.downloadListener());
            view.loadURL(base + "/file"); awaitCallback(renderer, () -> completed.finished == 1);
            assertEquals(0x8000_0000L, completed.id); assertEquals("binary.dat", completed.filename);
            assertEquals(payload.length, completed.expectedLength); assertEquals(base + "/file", completed.url);
            assertArrayEquals(payload, completed.bytes.toByteArray()); assertEquals(0, completed.failed);
            assertEquals("next", completed.events.get(0)); assertEquals("request", completed.events.get(1)); assertEquals("begin", completed.events.get(2));
            assertEquals("finish", completed.events.get(completed.events.size() - 1)); assertTrue(completed.events.contains("data"));
            byte[] snapshot = completed.chunks.get(0).clone();
            var denied = new DownloadProbe(view, ids); denied.allow = false; view.setDownloadListener(denied);
            view.loadURL(base + "/file"); awaitCallback(renderer, () -> denied.events.contains("request"));
            for (int i = 0; i < 5; i++) renderer.update();
            assertEquals(java.util.List.of("next", "request"), denied.events); assertEquals(0, denied.bytes.size());
            var replacing = new DownloadProbe(view, ids); var replacement = new DownloadProbe(view, ids);
            replacing.beginHook = () -> { replacement.id = replacing.id; view.setDownloadListener(replacement); };
            view.setDownloadListener(replacing); view.loadURL(base + "/file"); awaitCallback(renderer, () -> replacement.finished == 1);
            assertEquals(java.util.List.of("next", "request", "begin"), replacing.events);
            assertArrayEquals(payload, replacement.bytes.toByteArray()); assertSame(replacement, view.downloadListener());
            assertArrayEquals(snapshot, completed.chunks.get(0), "Copied SDK chunks remain valid after replacement and another download");
            var canceled = new DownloadProbe(view, ids); view.setDownloadListener(canceled); view.loadURL(base + "/slow");
            awaitCallback(renderer, () -> canceled.events.contains("begin")); view.cancelDownload(canceled.id);
            awaitCallback(renderer, () -> canceled.failed == 1); int receivedBeforeCancel = canceled.bytes.size();
            releaseSlow.countDown(); for (int i = 0; i < 12; i++) { renderer.update(); Thread.sleep(1); }
            assertEquals(0, canceled.finished); assertEquals(receivedBeforeCancel, canceled.bytes.size()); assertEquals(1, canceled.failed);
            var throwing = new DownloadProbe(view, ids); throwing.requestFailure = new IllegalStateException("Download request Java failure");
            view.setDownloadListener(throwing); view.loadURL(base + "/file");
            Throwable observed = null; long deadline = System.nanoTime() + 5_000_000_000L;
            while (observed == null && System.nanoTime() < deadline) {
                try { renderer.update(); } catch (IllegalStateException failure) { observed = failure; }
                Thread.sleep(1);
            }
            assertSame(throwing.requestFailure, observed); assertEquals(java.util.List.of("next", "request"), throwing.events);
            var recovered = new DownloadProbe(view, ids); view.setDownloadListener(recovered); view.loadURL(base + "/file");
            awaitCallback(renderer, () -> recovered.finished == 1); assertArrayEquals(payload, recovered.bytes.toByteArray());
            var invalid = new DownloadProbe(view, new java.util.concurrent.atomic.AtomicLong(0x1_0000_0000L));
            view.setDownloadListener(invalid); view.loadURL(base + "/file"); observed = null; deadline = System.nanoTime() + 5_000_000_000L;
            while (observed == null && System.nanoTime() < deadline) {
                try { renderer.update(); } catch (net.gamatron.ujr.platform.jni.exception.CPPException failure) { observed = failure; }
                Thread.sleep(1);
            }
            assertNotNull(observed); assertEquals("Invalid download id", observed.getMessage());
            assertEquals(java.util.List.of("next"), invalid.events); assertEquals(0, invalid.bytes.size());
            view.setDownloadListener(null); assertNull(view.downloadListener());
            var closing = new DownloadProbe(view, ids); closing.beginHook = view::close;
            view.setDownloadListener(closing); view.loadURL(base + "/file"); awaitCallback(renderer, () -> closing.events.contains("begin"));
            for (int i = 0; i < 12; i++) { renderer.update(); Thread.sleep(1); }
            assertEquals(java.util.List.of("next", "request", "begin"), closing.events);
            assertThrows(IllegalStateException.class, view::downloadListener);
        } finally { releaseSlow.countDown(); server.stop(0); }
    }

    private static final class DownloadProbe implements net.gamatron.ujr.api.listener.UltralightDownloadListener {
        final UltralightView view; final Thread owner = Thread.currentThread(); final java.util.concurrent.atomic.AtomicLong ids;
        final java.util.List<String> events = new java.util.ArrayList<>(); final java.util.List<byte[]> chunks = new java.util.ArrayList<>();
        final java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        long id, expectedLength; String url, filename; int finished, failed; boolean allow = true; Runnable beginHook;
        IllegalStateException requestFailure;
        DownloadProbe(UltralightView view, java.util.concurrent.atomic.AtomicLong ids) { this.view = view; this.ids = ids; }
        void caller(UltralightView caller) { assertEquals(view, caller); assertSame(owner, Thread.currentThread()); }
        @Override public long nextDownloadId(UltralightView caller) { caller(caller); events.add("next"); return id = ids.getAndIncrement(); }
        @Override public boolean onRequestDownload(UltralightView caller, long id, String url) {
            caller(caller); assertEquals(this.id, id); events.add("request"); this.url = url;
            if (requestFailure != null) throw requestFailure; return allow;
        }
        @Override public void onBeginDownload(UltralightView caller, long id, String url, String filename, long length) {
            caller(caller); assertEquals(this.id, id); events.add("begin"); this.url = url; this.filename = filename; expectedLength = length;
            if (beginHook != null) beginHook.run();
        }
        @Override public void onReceiveDataForDownload(UltralightView caller, long id, byte[] data) {
            caller(caller); assertEquals(this.id, id); events.add("data"); chunks.add(data); bytes.writeBytes(data);
        }
        @Override public void onFinishDownload(UltralightView caller, long id) { caller(caller); assertEquals(this.id, id); events.add("finish"); finished++; }
        @Override public void onFailDownload(UltralightView caller, long id) { caller(caller); assertEquals(this.id, id); events.add("fail"); failed++; }
    }

    private static void verifyScriptClassFailures(UltralightRenderer renderer) throws Exception {
        AtomicReference<DomJSValue> consumed = new AtomicReference<>();
        AtomicInteger destroyed = new AtomicInteger(); AtomicInteger mode = new AtomicInteger();
        try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(true).build());
             var api = view.createJSAPI("failure"); var definition = view.createJSClass("Failure")) {
            assertTrue(definition.setConstructor(call -> {
                String input = call.arguments()[0].toScriptString();
                if (input.equals("java")) throw new IllegalStateException("Class constructor Java failure");
                if (input.equals("script")) { var reason = call.context().createValueString("Constructor🐎"); consumed.set(reason); throw new DomJSThrow(reason); }
                if (input.equals("none")) return null;
                return new DomJSConstruction(501);
            }));
            assertTrue(definition.setDestructor(id -> { assertEquals(501, id); destroyed.incrementAndGet(); }));
            assertTrue(definition.addProperty("fail", invocation -> {
                if (mode.get() == 1) throw new IllegalStateException("Class getter Java failure");
                var reason = invocation.context().createValueString("Getter🐎"); consumed.set(reason); throw new DomJSThrow(reason);
            }, (invocation, value) -> {
                if (mode.get() == 1) throw new IllegalStateException("Class setter Java failure");
                var reason = invocation.context().createValueString("Setter🐎"); consumed.set(reason); throw new DomJSThrow(reason);
            }));
            assertTrue(definition.addMethod("methodFail", invocation -> {
                if (mode.get() == 1) throw new IllegalStateException("Class method Java failure");
                var reason = invocation.call().context().createValueString("Method🐎"); consumed.set(reason); throw new DomJSThrow(reason);
            }, 0));
            assertTrue(api.registerClass("Failure", definition)); assertTrue(view.attachJSAPI(api, 0)); load(renderer, view, "<body>Class failures</body>");
            assertEquals("Constructor🐎", view.evaluateScript("try{new failure.Failure('script')}catch(e){String(e)}")); assertTrue(consumed.get().isClosed());
            assertEquals("Class constructor Java failure", assertThrows(IllegalStateException.class,
                    () -> view.evaluateScript("new failure.Failure('java')")).getMessage());
            assertEquals("Error", view.evaluateScript("try{new failure.Failure('none')}catch(e){e.name}"));
            view.evaluateScript("window.instance=new failure.Failure('ok')");
            assertEquals("Method🐎", view.evaluateScript("try{instance.methodFail()}catch(e){String(e)}")); assertTrue(consumed.get().isClosed());
            assertEquals("Getter🐎", view.evaluateScript("try{instance.fail}catch(e){String(e)}")); assertTrue(consumed.get().isClosed());
            assertEquals("Setter🐎", view.evaluateScript("try{instance.fail=1}catch(e){String(e)}")); assertTrue(consumed.get().isClosed());
            mode.set(1);
            assertEquals("Class method Java failure", assertThrows(IllegalStateException.class, () -> view.evaluateScript("instance.methodFail()")).getMessage());
            assertEquals("Class getter Java failure", assertThrows(IllegalStateException.class, () -> view.evaluateScript("instance.fail")).getMessage());
            assertEquals("Class setter Java failure", assertThrows(IllegalStateException.class, () -> view.evaluateScript("instance.fail=1")).getMessage());
            load(renderer, view, "<body>Released</body>"); awaitCallback(renderer, () -> destroyed.get() == 1);
        }
    }

    private static void verifyScriptClasses(UltralightRenderer renderer) throws Exception {
        Thread owner = Thread.currentThread();
        var instances = new java.util.HashMap<Long, AtomicInteger>();
        AtomicInteger ids = new AtomicInteger(100), holdersClosed = new AtomicInteger(), destructors = new AtomicInteger();
        AtomicReference<DomJSContext> escapedContext = new AtomicReference<>();
        AtomicReference<DomJSValue> escapedArgument = new AtomicReference<>(), consumed = new AtomicReference<>();
        try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(true).build());
             var api = view.createJSAPI("classes"); var definition = view.createJSClass("Counter🐎")) {
            assertNull(view.createJSClass("")); assertThrows(net.gamatron.ujr.platform.jni.exception.CPPException.class, () -> view.createJSClass("Bad\0name"));
            assertTrue(definition.setDestructor(id -> { assertSame(owner, Thread.currentThread()); assertNotNull(instances.remove(id)); destructors.incrementAndGet(); }));
            assertTrue(definition.setConstructor(call -> {
                escapedContext.set(call.context()); escapedArgument.set(call.arguments()[0]);
                long id = ids.incrementAndGet(); instances.put(id, new AtomicInteger(call.arguments()[0].toNumber().intValue()));
                return new DomJSConstruction(id, () -> { assertSame(owner, Thread.currentThread()); assertNotNull(instances.remove(id)); holdersClosed.incrementAndGet(); });
            }));
            assertTrue(definition.addMethod("add", invocation -> {
                assertSame(owner, Thread.currentThread()); escapedContext.set(invocation.call().context());
                assertEquals(DomJSType.OBJECT, invocation.call().thisValue().getType());
                escapedArgument.set(invocation.call().arguments()[0]);
                var result = invocation.call().context().createValueNumber(instances.get(invocation.instance()).addAndGet(invocation.call().arguments()[0].toNumber().intValue()));
                consumed.set(result); return result;
            }, DomJSPropertyAttributes.DONT_ENUM));
            assertTrue(definition.addProperty("count", invocation -> {
                var result = invocation.context().createValueNumber(instances.get(invocation.instance()).get()); consumed.set(result); return result;
            }, (invocation, value) -> { escapedArgument.set(value); int number = value.toNumber().intValue(); if (number < 0) return false; instances.get(invocation.instance()).set(number); return true; }));
            assertTrue(definition.addProperty("label", invocation -> invocation.context().createValueString("Counter🐎"), null));
            assertTrue(definition.addStaticMethod("kind", call -> call.context().createValueString("native🐎")));
            assertTrue(api.registerClass("Counter", definition)); assertFalse(definition.addStaticMethod("late", call -> null));
            assertTrue(view.attachJSAPI(api, 0)); load(renderer, view, "<body>Classes</body>");
            assertEquals("native🐎", view.evaluateScript("classes.Counter.kind()"));
            assertEquals("true", view.evaluateScript("window.counter=new classes.Counter(10); counter instanceof classes.Counter"));
            assertThrows(IllegalStateException.class, () -> escapedContext.get().isAlive());
            assertThrows(IllegalStateException.class, () -> escapedArgument.get().isAlive());
            assertEquals("15", view.evaluateScript("String(counter.add(5))")); assertTrue(consumed.get().isClosed());
            assertEquals("22", view.evaluateScript("counter.count=22; String(counter.count)")); assertTrue(consumed.get().isClosed());
            assertThrows(IllegalStateException.class, () -> escapedArgument.get().isAlive());
            assertEquals("TypeError", view.evaluateScript("try{counter.count=-1}catch(e){e.name}"));
            assertEquals("Counter🐎", view.evaluateScript("counter.label='ignored'; counter.label"));
            assertEquals("TypeError", view.evaluateScript("try{classes.Counter.prototype.add.call({ },1)}catch(e){e.name}"));
            try (var context = view.jsContext(); var counter = context.evaluate("counter", "class.js")) {
                long id = counter.getInstance(definition); assertTrue(instances.containsKey(id));
                assertEquals(DomJSInstanceState.ATTACHED, counter.getInstanceState(definition));
                assertNotNull(counter.getInstanceHolder(definition)); assertTrue(counter.setExternalMemoryHint(1024)); assertTrue(counter.setExternalMemoryHint(0));
                assertThrows(net.gamatron.ujr.platform.jni.exception.CPPException.class, () -> counter.setExternalMemoryHint(-1));
                AtomicInteger redundant = new AtomicInteger(); AutoCloseable unused = redundant::incrementAndGet;
                try (var again = context.createObjectWithClassHolder(definition, id, unused)) {
                    assertFalse(again.holderTaken()); assertEquals(id, again.value().getInstance(definition));
                    try (var global = context.getGlobalObject()) { global.setProperty("again", again.value(), 0); }
                    assertEquals("true", view.evaluateScript("counter===again")); view.evaluateScript("delete window.again");
                    assertEquals(0, redundant.get());
                }
                unused.close(); assertEquals(1, redundant.get());
                var detached = counter.detachInstance(definition, true); assertEquals(id, detached.instance()); assertNotNull(detached.holder());
                assertEquals(DomJSInstanceState.DETACHED, counter.getInstanceState(definition)); assertEquals(0, counter.getInstance(definition)); assertNull(counter.getInstanceHolder(definition));
                assertEquals("TypeError", view.evaluateScript("try{counter.add(1)}catch(e){e.name}"));
                assertEquals(0, holdersClosed.get()); detached.holder().close(); assertEquals(1, holdersClosed.get());
                assertEquals(0, counter.detachInstance(definition, true).instance());
                try (var plain = context.createObject()) { assertEquals(DomJSInstanceState.NOT_AN_INSTANCE, plain.getInstanceState(definition)); assertFalse(plain.setExternalMemoryHint(12)); assertNull(plain.protectInstance(definition)); }
                assertThrows(net.gamatron.ujr.platform.jni.exception.CPPException.class, () -> context.createObjectWithClass(definition, 0, false));
            }
            long adopted = ids.incrementAndGet(); instances.put(adopted, new AtomicInteger(30));
            DomJSProtectedInstance firstProtection, secondProtection;
            try (var context = view.jsContext(); var object = context.createObjectWithClass(definition, adopted, true)) {
                assertEquals(adopted, object.getInstance(definition)); assertNull(object.getInstanceHolder(definition));
                firstProtection = object.protectInstance(definition); secondProtection = object.protectInstance(definition);
                assertNotNull(firstProtection); assertNotNull(secondProtection);
            }
            load(renderer, view, "<body>Gone</body>"); renderer.update(); assertEquals(0, destructors.get()); assertTrue(instances.containsKey(adopted));
            AtomicReference<Throwable> releaseFailure = new AtomicReference<>();
            Thread release = new Thread(() -> { try { firstProtection.close(); } catch (Throwable failure) { releaseFailure.set(failure); } });
            release.start(); release.join(5000); assertFalse(release.isAlive()); assertNull(releaseFailure.get());
            renderer.update(); assertEquals(0, destructors.get()); secondProtection.close(); awaitCallback(renderer, () -> destructors.get() == 1);
            firstProtection.close(); secondProtection.close(); assertFalse(instances.containsKey(adopted));
            AtomicInteger upgradedClosed = new AtomicInteger();
            try (var context = view.jsContext(); var borrowed = context.createObjectWithClass(definition, 599, false);
                 var upgraded = context.createObjectWithClassHolder(definition, 599, () -> { assertSame(owner, Thread.currentThread()); upgradedClosed.incrementAndGet(); })) {
                assertTrue(upgraded.holderTaken()); assertEquals(599, borrowed.getInstance(definition)); assertNotNull(borrowed.getInstanceHolder(definition));
                try (var protection = upgraded.value().protectInstance(definition)) {
                    var detached = borrowed.detachInstance(definition, true);
                    assertEquals(599, detached.instance()); assertNull(detached.holder());
                    assertEquals(DomJSInstanceState.DETACHED, upgraded.value().getInstanceState(definition));
                    renderer.update(); assertEquals(0, upgradedClosed.get());
                }
                awaitCallback(renderer, () -> upgradedClosed.get() == 1);
            }
            try (var context = view.jsContext()) {
                DomJSWeakRef unreferenced;
                try (var temporary = context.evaluate("new classes.Counter(8)", "class-gc.js")) { unreferenced = temporary.createWeakRef(); }
                try (var weak = unreferenced) {
                    AtomicInteger collected = new AtomicInteger(); weak.setCollectedCallback(c -> collected.incrementAndGet());
                    for (int i = 0; i < 30 && collected.get() == 0; i++) {
                        renderer.update(); assertTrue(context.collectGarbage());
                        try (var pressure = context.evaluate("(()=>{let a=[];for(let i=0;i<100000;i++)a.push({n:i});return a.length})()", "class-gc.js")) {
                            assertEquals(100000.0, pressure.toNumber());
                        }
                        renderer.update(); Thread.sleep(1);
                    }
                    assertEquals(1, collected.get()); assertNull(weak.lock());
                }
            }
            awaitCallback(renderer, () -> holdersClosed.get() == 2);
            assertEquals(2, holdersClosed.get(), "Unreferenced wrapper must release its holder after collection");
            view.evaluateScript("window.last=new classes.Counter(3)");
            definition.close(); assertEquals("7", view.evaluateScript("String(last.add(4))"));
            api.close(); assertEquals("TypeError", view.evaluateScript("try{new classes.Counter(1)}catch(e){e.name}"));
            load(renderer, view, "<body>Final teardown</body>"); awaitCallback(renderer, () -> holdersClosed.get() == 3);
            assertEquals(1, destructors.get()); assertTrue(instances.isEmpty());
        }
    }

    private static void verifyScriptAPIInjection(UltralightRenderer renderer) throws Exception {
        Thread owner = Thread.currentThread();
        try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(true).build());
             var api = view.createJSAPI("policy")) {
            assertTrue(api.setConstantNumber("answer", 42));
            AtomicReference<DomJSAPI> escaped = new AtomicReference<>();
            AtomicInteger calls = new AtomicInteger();
            view.setJSAPIInjectionFilter(request -> {
                assertSame(owner, Thread.currentThread()); assertEquals(view, request.view());
                assertEquals("policy", request.api().getRootPath()); assertNotNull(request.origin());
                assertTrue(request.mainFrame()); assertTrue(request.rulesAllow());
                escaped.set(request.api()); calls.incrementAndGet(); return false;
            });
            assertTrue(view.attachJSAPI(api, 0));
            load(renderer, view, "<body>Denied</body>");
            assertEquals("undefined", view.evaluateScript("typeof policy"));
            assertTrue(calls.get() > 0);
            assertThrows(IllegalStateException.class, () -> escaped.get().getRootPath());
            view.setJSAPIInjectionFilter(request -> { assertTrue(request.rulesAllow()); return true; });
            load(renderer, view, "<body>Allowed</body>"); assertEquals("42", view.evaluateScript("String(policy.answer)"));
            view.detachJSAPI(api);
            AtomicInteger mainFrames = new AtomicInteger(), subFrames = new AtomicInteger();
            view.setJSAPIInjectionFilter(request -> {
                assertFalse(request.rulesAllow()); assertEquals(view, request.view());
                if (request.mainFrame()) mainFrames.incrementAndGet(); else subFrames.incrementAndGet();
                return true;
            });
            assertTrue(view.attachJSAPI(api, DomJSAPIAttachFlags.ALL_FRAMES, "https://allowed.invalid"));
            load(renderer, view, "<iframe srcdoc='<body>Child</body>'></iframe>");
            assertEquals("42", view.evaluateScript("String(policy.answer)"));
            assertEquals("42", view.evaluateScript("String(document.querySelector('iframe').contentWindow.policy.answer)"));
            assertTrue(mainFrames.get() > 0); assertTrue(subFrames.get() > 0);
            view.setJSAPIInjectionFilter(null);
            load(renderer, view, "<body>Origin rules</body>"); assertEquals("undefined", view.evaluateScript("typeof policy"));
            view.setJSAPIInjectionFilter(request -> { throw new IllegalStateException("JSAPI filter failure"); });
            assertEquals("JSAPI filter failure", assertThrows(IllegalStateException.class,
                    () -> { load(renderer, view, "<body>Throwing policy</body>"); view.evaluateScript("typeof policy"); }).getMessage());
            view.setJSAPIInjectionFilter(null);
            load(renderer, view, "<body>Recovered</body>"); assertEquals("undefined", view.evaluateScript("typeof policy"));
            view.detachJSAPI(api); assertTrue(view.attachJSAPI(api, 0));
            load(renderer, view, "<body>Default policy</body>"); assertEquals("42", view.evaluateScript("String(policy.answer)"));
        }
    }

    private static void verifyScriptAsyncAPI(UltralightRenderer renderer) throws Exception {
        Thread owner = Thread.currentThread();
        try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(true).build());
             var api = view.createJSAPI("async.native")) {
            AtomicInteger volume = new AtomicInteger(10);
            AtomicReference<DomJSContext> getterContext = new AtomicReference<>();
            AtomicReference<DomJSValue> consumedGetter = new AtomicReference<>(), setterValue = new AtomicReference<>();
            assertTrue(api.bindProperty("volume", c -> {
                assertSame(owner, Thread.currentThread()); getterContext.set(c);
                var value = c.createValueNumber(volume.get()); consumedGetter.set(value); return value;
            }, (c, value) -> {
                assertSame(owner, Thread.currentThread()); setterValue.set(value);
                if (value.getType() != DomJSType.NUMBER || value.toNumber() < 0) return false;
                volume.set(value.toNumber().intValue()); return true;
            }));
            assertTrue(api.bindProperty("readOnly", c -> c.createValueNumber(17), null));
            assertTrue(api.bindProperty("scriptError", c -> { throw new DomJSThrow(c.createValueString("Getter rejection")); },
                (c, value) -> { throw new DomJSThrow(c.createValueString("Setter rejection")); }));
            assertTrue(api.bindProperty("javaError", c -> { throw new IllegalStateException("Java getter failure"); },
                (c, value) -> { throw new IllegalArgumentException("Java setter failure"); }));
            AtomicReference<DomJSAsyncCall> escaped = new AtomicReference<>();
            AtomicReference<String> input = new AtomicReference<>();
            assertTrue(api.bindAsyncFunction("echo", invocation -> {
                assertSame(owner, Thread.currentThread()); escaped.set(invocation);
                input.set(invocation.call().arguments()[0].toScriptString());
            }));
            AtomicReference<DomJSPromiseResolver> failedResolver = new AtomicReference<>();
            assertTrue(api.bindAsyncFunction("failure", invocation -> {
                failedResolver.set(invocation.resolver()); throw new IllegalStateException("Async Java failure");
            }));
            AtomicReference<DomJSValue> thrownValue = new AtomicReference<>();
            assertTrue(api.bindAsyncFunction("denied", invocation -> {
                var reason = invocation.call().context().createValueString("Denied 🐎"); thrownValue.set(reason); throw new DomJSThrow(reason);
            }));
            assertTrue(api.bindAsyncFunction("abandoned", invocation -> invocation.resolver().close()));
            assertFalse(api.bindAsyncFunction("bad..path", invocation -> fail("Invalid binding must not run")));
            assertTrue(view.attachJSAPI(api, 0)); load(renderer, view, "<body>Async API</body>");
            assertEquals("10", view.evaluateScript("String(async.native.volume)")); assertTrue(consumedGetter.get().isClosed());
            assertThrows(IllegalStateException.class, () -> getterContext.get().isAlive());
            assertEquals("23", view.evaluateScript("async.native.volume=23; String(async.native.volume)")); assertEquals(23, volume.get());
            assertThrows(IllegalStateException.class, () -> setterValue.get().toNumber());
            assertEquals("TypeError", view.evaluateScript("try { async.native.volume=-1; 'wrong' } catch(e) {e.name}")); assertEquals(23, volume.get());
            assertEquals("17", view.evaluateScript("async.native.readOnly=99; String(async.native.readOnly)"));
            assertEquals("TypeError", view.evaluateScript("(()=>{'use strict';try {async.native.readOnly=99;return 'wrong'} catch(e) {return e.name}})()"));
            assertEquals("Getter rejection", view.evaluateScript("try {async.native.scriptError; 'wrong'} catch(e) {String(e)}"));
            assertEquals("Setter rejection", view.evaluateScript("try {async.native.scriptError=1; 'wrong'} catch(e) {String(e)}"));
            assertEquals("Java getter failure", assertThrows(IllegalStateException.class, () -> view.evaluateScript("async.native.javaError")).getMessage());
            assertEquals("Java setter failure", assertThrows(IllegalArgumentException.class, () -> view.evaluateScript("async.native.javaError=1")).getMessage());
            try (var context = view.jsContext(); var promise = context.evaluate("async.native.echo('Žluťoučký 🐎')", "async.js")) {
                assertTrue(promise.isPromise()); assertEquals("Žluťoučký 🐎", input.get());
                assertThrows(IllegalStateException.class, () -> escaped.get().call().context().isAlive());
                assertThrows(IllegalStateException.class, () -> escaped.get().call().arguments()[0].toScriptString());
                var resolver = escaped.get().resolver(); AtomicInteger settled = new AtomicInteger();
                promise.promiseThen(result -> { assertFalse(result.rejected()); assertEquals("Žluťoučký 🐎", result.result().toScriptString()); settled.incrementAndGet(); });
                AtomicReference<Throwable> failure = new AtomicReference<>();
                Thread worker = new Thread(() -> {
                    try { assertFalse(resolver.isDetached()); resolver.complete(c -> c.createValueString(input.get())); resolver.close(); }
                    catch (Throwable problem) { failure.set(problem); }
                });
                worker.start(); worker.join(5000); assertFalse(worker.isAlive()); assertNull(failure.get());
                awaitCallback(renderer, () -> settled.get() == 1); assertTrue(resolver.isClosed());
                assertEquals("Async Java failure", assertThrows(IllegalStateException.class,
                    () -> context.evaluate("async.native.failure().catch(e=>window.failureCaught=true)", "failure.js")).getMessage());
                assertTrue(failedResolver.get().isClosed()); renderer.update();
                assertEquals("true", view.evaluateScript("String(window.failureCaught)"));
                try (var rejected = context.evaluate("async.native.denied()", "denied.js")) {
                    AtomicInteger denied = new AtomicInteger();
                    rejected.promiseThen(result -> { assertTrue(result.rejected()); assertEquals("Denied 🐎", result.result().toScriptString()); denied.incrementAndGet(); });
                    awaitCallback(renderer, () -> denied.get() == 1); assertTrue(thrownValue.get().isClosed());
                }
                try (var abandoned = context.evaluate("async.native.abandoned()", "abandoned.js")) {
                    AtomicInteger rejected = new AtomicInteger();
                    abandoned.promiseThen(result -> { assertTrue(result.rejected()); assertNotNull(result.result().getErrorDetails()); rejected.incrementAndGet(); });
                    awaitCallback(renderer, () -> rejected.get() == 1);
                }
                try (var detached = context.evaluate("async.native.echo('Detached result')", "detach.js")) {
                    var detachedResolver = escaped.get().resolver(); api.close(); assertTrue(detachedResolver.isDetached());
                    AtomicInteger settledAfterDetach = new AtomicInteger();
                    detached.promiseThen(result -> { assertFalse(result.rejected()); assertEquals("Still settles", result.result().toScriptString()); settledAfterDetach.incrementAndGet(); });
                    Thread detachedWorker = new Thread(() -> {
                        try { assertTrue(detachedResolver.isDetached()); detachedResolver.complete(c -> c.createValueString("Still settles")); detachedResolver.close(); }
                        catch (Throwable problem) { failure.set(problem); }
                    });
                    detachedWorker.start(); detachedWorker.join(5000); assertFalse(detachedWorker.isAlive()); assertNull(failure.get());
                    awaitCallback(renderer, () -> settledAfterDetach.get() == 1);
                }
            }
        }
    }

    private static void awaitCallback(UltralightRenderer renderer, java.util.function.BooleanSupplier complete) throws Exception {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (!complete.getAsBoolean() && System.nanoTime() < deadline) { renderer.update(); Thread.sleep(1); }
        assertTrue(complete.getAsBoolean(), "SDK callback did not finish");
    }

    private static void verifyScriptAPI(UltralightRenderer renderer) throws Exception {
        Thread owner = Thread.currentThread();
        try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(true).build());
             var api = view.createJSAPI("app.native")) {
            assertNotNull(api); assertEquals("app.native", api.getRootPath());
            assertNull(view.createJSAPI("ul.reserved")); assertNull(view.createJSAPI("bad..path"));
            assertTrue(api.setConstantNumber("answer", 42)); assertTrue(api.setConstantBoolean("enabled", true));
            assertTrue(api.setConstantString("title", "Žluťoučký 🐎")); assertTrue(api.setConstantJSON("options", "{\"nested\":{\"number\":7}}"));
            AtomicReference<DomJSCall> escaped = new AtomicReference<>();
            assertTrue(api.bindFunction("math.sum", call -> {
                assertSame(owner, Thread.currentThread()); escaped.set(call);
                assertEquals(DomJSDiagnosticsLevel.WARN, call.context().getCallDiagnostics());
                return call.context().createValueNumber(call.arguments()[0].toNumber() + call.arguments()[1].toNumber());
            }));
            api.setMetadata("math.sum", "{\"description\":\"Add two numbers\"}"); assertTrue(api.getSchema().contains("sum"));
            api.setDiagnostics(DomJSDiagnosticsLevel.WARN); assertEquals(DomJSDiagnosticsLevel.WARN, api.getDiagnostics());
            assertFalse(api.setConstantNumber("bad..path", 1));
            assertTrue(view.attachJSAPI(api, DomJSAPIAttachFlags.NONE)); assertFalse(view.attachJSAPI(api, 1 << 30));
            load(renderer, view, "<body>Native namespace</body>");
            assertEquals("[42,true,\"Žluťoučký 🐎\",7,42,true,true]", view.evaluateScript("JSON.stringify([app.native.answer, app.native.enabled,app.native.title,app.native.options.nested.number,app.native.math.sum(20,22),Object.isFrozen(app.native),Object.isFrozen(app.native.options.nested)])"));
            assertThrows(IllegalStateException.class, () -> escaped.get().context().isAlive());
            assertThrows(IllegalStateException.class, () -> escaped.get().arguments()[0].toNumber());
            assertEquals("42", view.evaluateScript("app.native.answer=99; String(app.native.answer)"));
            try (var context = view.jsContext(); var diagnostics = context.getDiagnosticsAPI()) {
                assertEquals("ul.diagnostics", diagnostics.getRootPath());
                assertEquals("warn", view.evaluateScript("ul.diagnostics.level('app.native')"));
                assertEquals("true", view.evaluateScript("String(ul.diagnostics.apis().includes('app.native'))"));
                context.emitDiagnostic("app.native: binding diagnostic fixture");
            }
            view.evaluateScript("window.events=[];app.native.on('tick', (...args)=>events.push(args))");
            api.emitEventJSON("tick", "[\"🐎\",7]"); renderer.update();
            assertEquals("[[\"🐎\",7]]", view.evaluateScript("JSON.stringify(events)"));
            view.detachJSAPI(api); api.emitEventJSON("tick", "[99]"); renderer.update();
            assertEquals("1", view.evaluateScript("String(events.length)"));
            load(renderer, view, "<body>Detached namespace</body>"); assertEquals("undefined", view.evaluateScript("typeof app"));
            assertTrue(view.attachJSAPI(api, 0)); load(renderer, view, "<body>Reattached</body>");
            view.evaluateScript("window.savedSum=app.native.math.sum");
            try (var owning = api.retain(); var borrowed = api.borrow()) {
                api.close(); assertEquals("42", view.evaluateScript("String(savedSum(20,22))"));
                owning.close(); assertEquals("ULJS_DETACHED", view.evaluateScript("try { savedSum(1,2); 'wrong' } catch(e) {e.code}"));
                assertEquals("app.native", borrowed.getRootPath());
            }
            try (var context = view.jsContext(); var promise = context.createPromise(); var number = context.createValueNumber(42)) {
                AtomicInteger settled = new AtomicInteger(); AtomicReference<DomJSPromiseSettled> escapedSettlement = new AtomicReference<>();
                assertTrue(promise.value().isPromise()); assertFalse(promise.resolver().isDetached());
                assertTrue(promise.value().promiseThen(result -> {
                    assertSame(owner, Thread.currentThread()); assertFalse(result.rejected()); assertEquals(42.0, result.result().toNumber());
                    escapedSettlement.set(result); settled.incrementAndGet();
                }));
                promise.resolver().resolve(number); promise.resolver().reject(number); assertEquals(0, settled.get());
                promise.resolver().complete(c -> { fail("Only the first settlement may run"); return null; });
                awaitCallback(renderer, () -> settled.get() == 1); assertTrue(number.isAlive());
                assertThrows(IllegalStateException.class, () -> escapedSettlement.get().result().toNumber());
                assertFalse(number.promiseThen(result -> fail("Not a promise")));
            }
            try (var context = view.jsContext(); var promise = context.createPromise()) {
                AtomicInteger settled = new AtomicInteger(); AtomicReference<DomJSValue> consumed = new AtomicReference<>();
                assertTrue(promise.value().promiseThen(result -> { assertFalse(result.rejected()); assertEquals("Worker 🐎", result.result().toScriptString()); settled.incrementAndGet(); }));
                AtomicReference<Throwable> failure = new AtomicReference<>();
                Thread worker = new Thread(() -> {
                    try {
                        promise.resolver().complete(c -> { assertSame(owner, Thread.currentThread()); var value = c.createValueString("Worker 🐎"); consumed.set(value); return value; });
                        promise.resolver().close();
                    } catch (Throwable problem) { failure.set(problem); }
                });
                worker.start(); worker.join(5000); assertFalse(worker.isAlive()); assertNull(failure.get());
                awaitCallback(renderer, () -> settled.get() == 1); assertTrue(consumed.get().isClosed());
                assertThrows(IllegalStateException.class, () -> promise.resolver().isDetached());
            }
            try (var context = view.jsContext(); var promise = context.createPromise()) {
                AtomicInteger settled = new AtomicInteger();
                promise.value().promiseThen(result -> { assertTrue(result.rejected()); assertEquals("Script rejection", result.result().toScriptString()); settled.incrementAndGet(); });
                promise.resolver().complete(c -> { throw new DomJSThrow(c.createValueString("Script rejection")); });
                awaitCallback(renderer, () -> settled.get() == 1);
            }
            try (var context = view.jsContext(); var promise = context.createPromise()) {
                AtomicInteger settled = new AtomicInteger(), skipped = new AtomicInteger();
                promise.value().promiseThen(result -> { assertTrue(result.rejected()); assertNull(result.result()); assertFalse(result.context().isAlive()); settled.incrementAndGet(); });
                load(renderer, view, "<body>Promise page gone</body>"); awaitCallback(renderer, () -> settled.get() == 1);
                promise.resolver().complete(c -> { skipped.incrementAndGet(); return null; }); renderer.update(); assertEquals(0, skipped.get());
            }
            try (var context = view.jsContext(); var promise = context.createPromise()) {
                AtomicInteger settled = new AtomicInteger();
                promise.value().promiseThen(result -> { assertTrue(result.rejected()); assertNotNull(result.result().getErrorDetails()); settled.incrementAndGet(); });
                promise.resolver().close(); awaitCallback(renderer, () -> settled.get() == 1);
            }
            try (var context = view.jsContext(); var promise = context.createPromise()) {
                promise.resolver().complete(c -> { throw new IllegalStateException("Promise completion failure"); });
                Throwable failure = null; long deadline = System.nanoTime() + 5_000_000_000L;
                while (failure == null && System.nanoTime() < deadline) {
                    try { renderer.update(); } catch (Throwable problem) { failure = problem; } Thread.sleep(1);
                }
                assertNotNull(failure); assertEquals("Promise completion failure", failure.getMessage());
            }
        }
    }

    private static java.lang.ref.WeakReference<Object> registerCollectedPayload(DomJSWeakRef weak) {
        Object payload = new Object();
        weak.setCollectedCallback(context -> payload.hashCode());
        return new java.lang.ref.WeakReference<>(payload);
    }

    private static void verifyScriptRuntime(UltralightRenderer renderer) throws Exception {
        Thread owner = Thread.currentThread();
        try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(true).build())) {
            load(renderer, view, "<body>Runtime</body>");
            try (var context = view.jsContext(); var object = context.createObject(); var primitive = context.createValueNumber(42);
                 var weak = object.createWeakRef()) {
                assertNotNull(weak); assertNull(primitive.createWeakRef());
                var stats = context.getHandleStats(); assertEquals(1, stats.weakRefs());
                assertEquals(DomJSType.COUNT, stats.valuesByType().length); assertTrue(stats.totalValues() >= 2);
                assertTrue(stats.valuesByType()[DomJSType.OBJECT] >= 1);
                var copiedCounts = stats.valuesByType(); copiedCounts[DomJSType.OBJECT] = -1;
                assertTrue(stats.valuesByType()[DomJSType.OBJECT] >= 1);
                try (var locked = weak.lock()) { assertNotNull(locked); assertTrue(locked.isAlive()); assertEquals(DomJSType.OBJECT, locked.getType()); }
                var payload = registerCollectedPayload(weak); assertNotNull(payload.get());
                weak.setCollectedCallback(null); renderer.update();
                for (int i = 0; i < 20 && payload.get() != null; i++) { System.gc(); Thread.sleep(10); }
                assertNull(payload.get(), "Replacing weak callbacks must release the old Java payload");
                AtomicInteger actualCollections = new AtomicInteger();
                AtomicReference<DomJSContext> collectedContext = new AtomicReference<>();
                DomJSWeakRef transientWeak;
                try (var temporary = context.createObject()) { transientWeak = temporary.createWeakRef(); }
                try (var transientHandle = transientWeak) {
                    transientHandle.setCollectedCallback(c -> {
                        assertSame(owner, Thread.currentThread()); assertTrue(c.isAlive());
                        collectedContext.set(c); actualCollections.incrementAndGet();
                    });
                    for (int i = 0; i < 30 && actualCollections.get() == 0; i++) {
                        renderer.update(); assertTrue(context.collectGarbage());
                        try (var pressure = context.evaluate("(()=>{let a=[];for(let i=0;i<100000;i++)a.push({n:i});return a.length})()", "gc.js")) {
                            assertEquals(100000.0, pressure.toNumber());
                        }
                        renderer.update(); Thread.sleep(1);
                    }
                    assertEquals(1, actualCollections.get()); assertNull(transientHandle.lock());
                    assertThrows(IllegalStateException.class, () -> collectedContext.get().isAlive());
                    renderer.update(); assertEquals(1, actualCollections.get());
                }
                AtomicInteger collected = new AtomicInteger(); weak.setCollectedCallback(c -> collected.incrementAndGet());
                AtomicReference<DomJSContext> escaped = new AtomicReference<>(), retained = new AtomicReference<>();
                AtomicReference<Throwable> workerFailure = new AtomicReference<>();
                var calls = new java.util.ArrayList<Integer>();
                Thread poster = new Thread(() -> {
                    try {
                        context.postTask(c -> {
                            assertSame(owner, Thread.currentThread()); assertTrue(c.isAlive()); escaped.set(c); retained.set(c.retain()); calls.add(1);
                            c.postTask(nested -> calls.add(3));
                            try (var number = c.evaluate("6*7", "task.js")) { assertEquals(42.0, number.toNumber()); }
                        });
                        context.postTask(c -> calls.add(2));
                    } catch (Throwable problem) { workerFailure.set(problem); }
                });
                poster.start(); poster.join(5000); assertFalse(poster.isAlive()); assertNull(workerFailure.get()); assertTrue(calls.isEmpty());
                renderer.update(); assertEquals(java.util.List.of(1,2), calls);
                assertThrows(IllegalStateException.class, () -> escaped.get().isAlive());
                try (var alias = retained.get()) { assertTrue(alias.isAlive()); }
                renderer.update(); assertEquals(java.util.List.of(1,2,3), calls);
                try (var alias = context.retain()) { alias.postTask(c -> calls.add(4)); }
                renderer.update(); assertEquals(java.util.List.of(1,2,3,4), calls);
                context.postTask(c -> { throw new IllegalStateException("Context task failure"); });
                assertEquals("Context task failure", assertThrows(IllegalStateException.class, renderer::update).getMessage());
                AtomicInteger destroyed = new AtomicInteger(), skipped = new AtomicInteger();
                AtomicReference<DomJSContext> deadCallback = new AtomicReference<>();
                context.addDestroyedCallback(c -> { assertSame(owner, Thread.currentThread()); assertFalse(c.isAlive()); deadCallback.set(c); destroyed.incrementAndGet(); });
                context.addDestroyedCallback(c -> destroyed.incrementAndGet());
                context.postTask(c -> skipped.incrementAndGet());
                load(renderer, view, "<body>New runtime page</body>");
                assertEquals(2, destroyed.get()); assertEquals(1, skipped.get(), "Task can run before asynchronous navigation destroys its context"); assertEquals(0, collected.get());
                assertNull(weak.lock()); assertEquals(0, context.getHandleStats().weakRefs());
                assertFalse(context.collectGarbage());
                assertThrows(IllegalStateException.class, () -> deadCallback.get().isAlive());
                context.addDestroyedCallback(c -> destroyed.incrementAndGet()); renderer.update(); assertEquals(2, destroyed.get());
                context.postTask(c -> skipped.incrementAndGet()); renderer.update(); assertEquals(1, skipped.get());
            }
            try (var context = view.jsContext()) {
                var started = new java.util.concurrent.CountDownLatch(1);
                var release = new java.util.concurrent.CountDownLatch(1);
                AtomicInteger result = new AtomicInteger(), completed = new AtomicInteger();
                AtomicReference<Throwable> wrongThread = new AtomicReference<>();
                context.runOnWorker(() -> {
                    assertNotSame(owner, Thread.currentThread());
                    try { context.createObject(); } catch (Throwable expected) { wrongThread.set(expected); }
                    started.countDown();
                    try { if (!release.await(5, java.util.concurrent.TimeUnit.SECONDS)) throw new IllegalStateException("Worker release timed out"); }
                    catch (InterruptedException problem) { throw new RuntimeException(problem); }
                    result.set(42);
                }, () -> { assertSame(owner, Thread.currentThread()); assertEquals(42, result.get()); completed.incrementAndGet(); });
                assertTrue(started.await(5, java.util.concurrent.TimeUnit.SECONDS)); assertInstanceOf(IllegalStateException.class, wrongThread.get());
                load(renderer, view, "<body>Worker survives navigation</body>"); release.countDown();
                long deadline = System.nanoTime() + 5_000_000_000L;
                while (completed.get() == 0 && System.nanoTime() < deadline) { renderer.update(); Thread.sleep(1); }
                assertEquals(1, completed.get());
                AtomicInteger finishedErrors = new AtomicInteger();
                context.runOnWorker(() -> { throw new IllegalStateException("Worker computation failure"); }, finishedErrors::incrementAndGet);
                Throwable failure = null; deadline = System.nanoTime() + 5_000_000_000L;
                while (failure == null && System.nanoTime() < deadline) {
                    try { renderer.update(); } catch (Throwable problem) { failure = problem; } Thread.sleep(1);
                }
                assertNotNull(failure); assertEquals("Worker computation failure", failure.getMessage()); assertEquals(1, finishedErrors.get());
                context.runOnWorker(() -> {}, () -> { throw new IllegalArgumentException("Worker completion failure"); });
                failure = null; deadline = System.nanoTime() + 5_000_000_000L;
                while (failure == null && System.nanoTime() < deadline) {
                    try { renderer.update(); } catch (Throwable problem) { failure = problem; } Thread.sleep(1);
                }
                assertNotNull(failure); assertEquals("Worker completion failure", failure.getMessage());
            }
        }
        var pendingView = renderer.createView(100, 80, new UltralightViewConfigBuilder().enableJavascript(true).build());
        load(renderer, pendingView, "<body>Cancelled task</body>");
        try (var context = pendingView.jsContext()) {
            AtomicInteger skipped = new AtomicInteger(); context.postTask(c -> skipped.incrementAndGet());
            pendingView.close(); renderer.update(); assertEquals(0, skipped.get());
        } finally { pendingView.close(); }
    }

    private static void verifyScriptBuffers(UltralightRenderer renderer) throws Exception {
        try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(true).build());
             var other = renderer.createView(100, 80, new UltralightViewConfigBuilder().enableJavascript(true).build())) {
            load(renderer, view, "<body>Buffers</body>"); load(renderer, other, "<body>Other buffers</body>");
            try (var context = view.jsContext(); var foreign = other.jsContext(); var global = context.getGlobalObject();
                 var buffer = context.createArrayBuffer(new byte[]{0, 1, (byte)255, 3});
                 var plain = context.createValueNumber(42); var empty = context.createArrayBuffer(new byte[0])) {
                assertTrue(buffer.isArrayBuffer()); assertEquals(4, buffer.getArrayBufferByteLength());
                assertArrayEquals(new byte[]{0, 1, (byte)255, 3}, buffer.copyArrayBufferBytes());
                assertFalse(buffer.detachArrayBuffer()); // Taking bytes pins the SDK buffer.
                assertArrayEquals(new byte[0], empty.copyArrayBufferBytes());
                assertArrayEquals(new byte[0], empty.copyArrayBufferViaBuffer());
                assertFalse(plain.isArrayBuffer()); assertNull(plain.copyArrayBufferBytes()); assertNull(plain.copyArrayBufferViaBuffer());
                assertFalse(plain.detachArrayBuffer()); assertNull(plain.getTypedArrayInfo()); assertNull(plain.getTypedArrayBuffer());
                assertEquals(DomJSTypedArrayType.NONE, plain.getTypedArrayType());
                try (var copied = context.createArrayBuffer(new byte[]{4, 5, 6})) {
                    assertArrayEquals(new byte[]{4,5,6}, copied.copyArrayBufferViaBuffer()); assertFalse(copied.detachArrayBuffer());
                }
                try (var detachable = context.createArrayBuffer(new byte[]{10, 20, 30, 40});
                     var typed = context.createTypedArrayFromArrayBuffer(DomJSTypedArrayType.UINT8, detachable, 1, 2);
                     var alias = typed.getTypedArrayBuffer()) {
                    assertEquals(2, typed.getTypedArrayLength()); assertEquals(DomJSTypedArrayType.UINT8, typed.getTypedArrayType());
                    assertTrue(alias.isArrayBuffer()); assertEquals(4, alias.getArrayBufferByteLength());
                    assertTrue(detachable.detachArrayBuffer()); assertTrue(detachable.detachArrayBuffer());
                    assertEquals(0, alias.getArrayBufferByteLength()); assertEquals(0, typed.getTypedArrayLength());
                    assertNull(detachable.copyArrayBufferBytes()); assertNull(detachable.copyArrayBufferViaBuffer());
                    var info = typed.getTypedArrayInfo(); assertEquals(DomJSTypedArrayType.UINT8, info.type());
                    assertNull(info.bytes()); assertEquals(0, info.byteLength()); assertEquals(0, info.length());
                }
                int[] widths = {0,1,1,1,2,2,4,4,4,8,8,8};
                for (int type = 1; type < widths.length; type++) {
                    try (var typed = context.createTypedArray(type, 3); var array = typed.getTypedArrayBuffer()) {
                        assertNotNull(typed); assertEquals(type, typed.getTypedArrayType()); assertEquals(3, typed.getTypedArrayLength());
                        var info = typed.getTypedArrayInfo(); assertEquals(type, info.type()); assertEquals(3, info.length());
                        assertEquals(3 * widths[type], info.byteLength()); assertEquals(0, info.byteOffset());
                        assertArrayEquals(new byte[3 * widths[type]], info.bytes()); assertFalse(array.detachArrayBuffer());
                    }
                }
                var shared = java.nio.ByteBuffer.allocateDirect(8).order(java.nio.ByteOrder.nativeOrder());
                shared.put(new byte[]{99,98,10,20,30,40,97,96}); shared.position(2); shared.limit(6);
                try (var array = context.createArrayBufferFromBuffer(shared);
                     var typed = context.createTypedArrayFromArrayBuffer(DomJSTypedArrayType.UINT8, array, 1, 2)) {
                    assertEquals(4, array.getArrayBufferByteLength()); assertEquals(2, shared.position()); assertEquals(6, shared.limit());
                    global.setProperty("sharedBytes", typed, 0);
                    view.evaluateScript("sharedBytes[0]=77"); assertEquals(77, Byte.toUnsignedInt(shared.get(3)));
                    shared.put(4, (byte)88); assertEquals("88", view.evaluateScript("String(sharedBytes[1])"));
                    var snapshot = typed.getTypedArrayInfo(); assertEquals(1, snapshot.byteOffset()); assertEquals(2, snapshot.length());
                    assertArrayEquals(new byte[]{77,88}, snapshot.bytes());
                    snapshot.bytes()[0] = 0; assertArrayEquals(new byte[]{77,88}, snapshot.bytes());
                    assertFalse(array.detachArrayBuffer());
                    assertNull(context.createTypedArrayFromArrayBuffer(DomJSTypedArrayType.UINT16, array, 1, 1));
                    assertNull(context.createTypedArrayFromArrayBuffer(DomJSTypedArrayType.UINT8, array, 3, 2));
                    assertNull(foreign.createTypedArrayFromArrayBuffer(DomJSTypedArrayType.UINT8, array, 0, 4));
                    load(renderer, view, "<body>New buffer page</body>");
                    assertFalse(array.isAlive()); assertNull(array.copyArrayBufferBytes()); assertNull(array.copyArrayBufferViaBuffer());
                    assertNull(typed.getTypedArrayInfo()); assertNull(context.createArrayBuffer(new byte[]{1}));
                    assertArrayEquals(new byte[]{77,88}, snapshot.bytes());
                }
            }
            try (var context = view.jsContext(); var global = context.getGlobalObject()) {
                var direct = java.nio.ByteBuffer.allocateDirect(4).order(java.nio.ByteOrder.nativeOrder()); direct.putShort(0, (short)123); direct.putShort(2, (short)-456);
                try (var typed = context.createTypedArrayFromBuffer(DomJSTypedArrayType.INT16, direct)) {
                    global.setProperty("shorts", typed, 0); assertEquals("123,-456", view.evaluateScript("Array.from(shorts).join(',')"));
                    view.evaluateScript("shorts[1]=789"); assertEquals(789, direct.getShort(2));
                }
                assertNull(context.createTypedArrayFromBuffer(DomJSTypedArrayType.INT16, java.nio.ByteBuffer.allocateDirect(3)));
                assertNull(context.createTypedArray(DomJSTypedArrayType.NONE, 1));
                assertThrows(RuntimeException.class, () -> context.createArrayBufferFromBuffer(java.nio.ByteBuffer.allocate(4)));
                assertThrows(RuntimeException.class, () -> context.createArrayBufferFromBuffer(java.nio.ByteBuffer.allocateDirect(4).asReadOnlyBuffer()));
                assertThrows(RuntimeException.class, () -> context.createTypedArray(999, 1));
                assertThrows(RuntimeException.class, () -> context.createTypedArray(DomJSTypedArrayType.UINT8, -1));
                assertThrows(RuntimeException.class, () -> context.createArrayBuffer(null));
            }
        }
    }

    private static void verifyGamepad(UltralightRenderer renderer) throws Exception {
        var connected = net.gamatron.ujr.api.event.UlGamepadEventType.CONNECTED;
        var disconnected = net.gamatron.ujr.api.event.UlGamepadEventType.DISCONNECTED;
        try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(true).build())) {
            load(renderer, view, "<body>Gamepad</body>"); view.focus();
            view.evaluateScript("window.padEvents=[]; addEventListener('gamepadconnected', e=>padEvents.push('connected:'+e.gamepad.index)); addEventListener('gamepaddisconnected', e=>padEvents.push('disconnected:'+e.gamepad.index));");
            renderer.setGamepadDetails(1, "Žluťoučký 🐎", 2, 3);
            renderer.fireGamepadEvent(new net.gamatron.ujr.api.event.UlGamepadEvent(connected, 1));
            renderer.fireGamepadAxisEvent(new net.gamatron.ujr.api.event.UlGamepadAxisEvent(1, 0, -0.75));
            renderer.fireGamepadAxisEvent(new net.gamatron.ujr.api.event.UlGamepadAxisEvent(1, 1, 1));
            renderer.fireGamepadButtonEvent(new net.gamatron.ujr.api.event.UlGamepadButtonEvent(1, 2, 0.25));
            renderer.update();
            assertEquals("{\"id\":\"Žluťoučký 🐎\",\"index\":1,\"connected\":true,\"axes\":[-0.75,1],\"buttons\":[[0,false],[0,false],[0.25,true]],\"slot0\":null}", view.evaluateScript("JSON.stringify((p=>({id:p.id,index:p.index,connected:p.connected,axes:Array.from(p.axes),buttons:Array.from(p.buttons,b=>[b.value,b.pressed]),slot0:navigator.getGamepads()[0]}))(navigator.getGamepads()[1]))"));
            renderer.fireGamepadButtonEvent(new net.gamatron.ujr.api.event.UlGamepadButtonEvent(1, 2, 0)); renderer.update();
            assertEquals("false", view.evaluateScript("String(navigator.getGamepads()[1].buttons[2].pressed)"));
            renderer.fireGamepadEvent(new net.gamatron.ujr.api.event.UlGamepadEvent(disconnected, 1)); renderer.update();
            assertEquals("null", view.evaluateScript("JSON.stringify(navigator.getGamepads()[1])"));
            assertEquals("connected:1,disconnected:1", view.evaluateScript("padEvents.join(',')"));
        }
        assertThrows(IllegalArgumentException.class, () -> renderer.setGamepadDetails(-1, "bad", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> renderer.setGamepadDetails(0, "bad", 0x1_0000_0000L, 1));
        assertThrows(NullPointerException.class, () -> renderer.setGamepadDetails(0, null, 1, 1));
        assertThrows(NullPointerException.class, () -> renderer.fireGamepadEvent(null));
        assertThrows(IllegalArgumentException.class, () -> new net.gamatron.ujr.api.event.UlGamepadAxisEvent(1, 0, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new net.gamatron.ujr.api.event.UlGamepadAxisEvent(1, 0, 1.01));
        assertThrows(IllegalArgumentException.class, () -> new net.gamatron.ujr.api.event.UlGamepadButtonEvent(1, 0, -0.1));
    }

    private static void verifyRendererTasks(UltralightRenderer renderer) throws Exception {
        Thread owner = Thread.currentThread();
        var calls = new java.util.ArrayList<Integer>();
        AtomicReference<Throwable> workerFailure = new AtomicReference<>();
        Thread worker = new Thread(() -> {
            try {
                renderer.postTask(() -> { assertSame(owner, Thread.currentThread()); calls.add(1); renderer.postTask(() -> calls.add(3)); });
                renderer.postTask(() -> calls.add(2));
            } catch (Throwable failure) { workerFailure.set(failure); }
        });
        worker.start(); worker.join(5000); assertFalse(worker.isAlive()); assertNull(workerFailure.get()); assertTrue(calls.isEmpty());
        renderer.update(); assertEquals(java.util.List.of(1, 2), calls);
        renderer.update(); assertEquals(java.util.List.of(1, 2, 3), calls);
        AtomicInteger delayed = new AtomicInteger();
        long postedAt = System.nanoTime();
        renderer.postDelayedTask(30, () -> { assertSame(owner, Thread.currentThread()); assertTrue(System.nanoTime() - postedAt >= 30_000_000L); delayed.incrementAndGet(); });
        Thread.sleep(50); assertEquals(0, delayed.get());
        renderer.update(); assertEquals(1, delayed.get()); renderer.update(); assertEquals(1, delayed.get());
        renderer.postDelayedTask(0, () -> calls.add(4)); renderer.postDelayedTask(0, () -> calls.add(5));
        renderer.update(); assertEquals(java.util.List.of(1, 2, 3, 4, 5), calls);
        renderer.postTask(() -> { throw new IllegalStateException("Renderer task failure"); });
        renderer.postTask(() -> {
            Thread concurrent = new Thread(() -> { try { renderer.postTask(() -> calls.add(6)); } catch (Throwable failure) { workerFailure.set(failure); } });
            concurrent.start();
            try { concurrent.join(5000); } catch (InterruptedException failure) { throw new RuntimeException(failure); }
            assertFalse(concurrent.isAlive());
        });
        assertEquals("Renderer task failure", assertThrows(IllegalStateException.class, renderer::update).getMessage());
        assertNull(workerFailure.get()); renderer.update(); assertEquals(java.util.List.of(1, 2, 3, 4, 5, 6), calls);
        assertThrows(IllegalArgumentException.class, () -> renderer.postDelayedTask(Double.NaN, () -> {}));
        assertThrows(IllegalArgumentException.class, () -> renderer.postDelayedTask(-1, () -> {}));
        assertThrows(NullPointerException.class, () -> renderer.postTask(null));
    }

    private static void verifyEditor(UltralightRenderer renderer, java.util.List<PaddedSurface> surfaces) throws Exception {
        try (var view = renderer.createView(320, 160, new UltralightViewConfigBuilder().enableJavascript(true).build())) {
            var surface = surfaces.get(surfaces.size() - 1);
            var states = new java.util.ArrayList<net.gamatron.ujr.api.editor.EditableState>();
            AtomicInteger updates = new AtomicInteger(), discards = new AtomicInteger();
            var listener = new net.gamatron.ujr.api.listener.UltralightEditorListener() {
                @Override public void onChangeEditableState(UltralightView caller, net.gamatron.ujr.api.editor.EditableState state) { assertEquals(view, caller); states.add(state); }
                @Override public void onUpdateComposition(UltralightView caller) { assertEquals(view, caller); updates.incrementAndGet(); }
                @Override public void onDiscardComposition(UltralightView caller) { discards.incrementAndGet(); }
            };
            view.setEditorListener(listener); assertSame(listener, view.editorListener());
            load(renderer, view, "<body><input id='edit' value='A🦄B' inputmode='numeric' enterkeyhint='search'><input id='readonly' readonly value='locked'></body>");
            view.focus(); view.evaluateScript("document.getElementById('edit').focus(); document.getElementById('edit').setSelectionRange(1,3)");
            paint(renderer, view);
            assertEquals(new net.gamatron.ujr.api.editor.CompositionRange(1, 3), view.selectionOffsets());
            var state = states.get(states.size() - 1); assertEquals(net.gamatron.ujr.api.config.UlEditableType.TEXT, state.type());
            assertTrue(state.mutable()); assertTrue(state.viewHasFocus());
            assertEquals(net.gamatron.ujr.api.config.UlInputMode.NUMERIC, state.inputMode());
            assertEquals(net.gamatron.ujr.api.config.UlEnterKeyHint.SEARCH, state.enterKeyHint()); assertTrue(state.bounds().height() > 0);
            assertEquals("🦄", view.textInRange(1, 3));
            view.evaluateScript("document.getElementById('edit').setSelectionRange(4,4)");
            assertTrue(view.caretBounds().height() > 0);
            var segments = new net.gamatron.ujr.api.editor.CompositionSegment[]{
                new net.gamatron.ujr.api.editor.CompositionSegment(new net.gamatron.ujr.api.editor.CompositionRange(0, 1), DomColor.rgba(1, 0, 0, 1), DomColor.unset(), false),
                new net.gamatron.ujr.api.editor.CompositionSegment(new net.gamatron.ujr.api.editor.CompositionRange(1, 3), DomColor.unset(), DomColor.rgba(0, 1, 0, .25f), true)
            };
            assertTrue(view.setComposition("Ž🐎", segments, new net.gamatron.ujr.api.editor.CompositionRange(3, 3)));
            assertTrue(view.hasComposition()); assertEquals(3, view.compositionCharacterCount());
            assertEquals(new net.gamatron.ujr.api.editor.CompositionRange(4, 7), view.compositionOffsets());
            assertEquals(new net.gamatron.ujr.api.editor.CompositionRange(7, 7), view.selectionOffsets());
            assertEquals("Ž🐎", view.textInRange(4, 7)); paint(renderer, view);
            assertTrue(view.compositionBounds().width() > 0); assertTrue(view.compositionCharacterBounds(0).height() > 0);
            var compositionBounds = view.compositionBounds();
            var firstCharacter = view.compositionCharacterBounds(0);
            var capture = new java.awt.image.BufferedImage(surface.width, surface.height, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < surface.height; y++) for (int x = 0; x < surface.width; x++) capture.setRGB(x, y, surface.pixel(x, y));
            javax.imageio.ImageIO.write(capture, "png", java.nio.file.Path.of("build/editor-composition.png").toFile());
            int redPixels = 0;
            for (int y = Math.max(0, (int) compositionBounds.top() - 2); y < Math.min(surface.height, (int) Math.ceil(compositionBounds.bottom()) + 2); y++) {
                for (int x = Math.max(0, (int) compositionBounds.left() - 2); x < Math.min(surface.width, (int) Math.ceil(compositionBounds.right()) + 2); x++) {
                    int pixel = surface.pixel(x, y), r = (pixel >>> 16) & 255, g = (pixel >>> 8) & 255, b = pixel & 255;
                    if (x >= firstCharacter.left() && x < firstCharacter.right() && r > g + 40 && r > b + 40) redPixels++;
                }
            }
            assertTrue(redPixels > 0, "Composition underline must render red");
            assertEquals(0, view.compositionCharacterBounds(99).height()); assertTrue(updates.get() > 0);
            assertTrue(view.finishComposition()); assertFalse(view.hasComposition()); assertNull(view.compositionOffsets());
            assertTrue(view.setComposition("tmp", null, new net.gamatron.ujr.api.editor.CompositionRange(0, 3)));
            assertTrue(view.cancelComposition()); assertFalse(view.hasComposition());
            assertEquals("A🦄BŽ🐎", view.textInRange(0, 99));
            assertTrue(view.commitComposition("!")); assertEquals("A🦄BŽ🐎!", view.textInRange(0, 99));
            assertTrue(view.replaceTextInRange(1, 3, "🐈")); assertEquals("A🐈BŽ🐎!", view.textInRange(0, 99));
            int beforeDiscard = discards.get();
            assertTrue(view.setComposition("kept", null, new net.gamatron.ujr.api.editor.CompositionRange(4, 4)));
            view.evaluateScript("document.getElementById('readonly').focus()");
            assertTrue(discards.get() > beforeDiscard); assertFalse(view.hasComposition());
            assertFalse(states.get(states.size() - 1).mutable()); assertFalse(view.setComposition("no", null, new net.gamatron.ujr.api.editor.CompositionRange(2, 2)));
            assertEquals(0, view.compositionBounds().width());
            view.evaluateScript("document.getElementById('edit').focus(); document.getElementById('edit').setSelectionRange(0,0)");
            view.unfocus(); assertFalse(states.get(states.size() - 1).viewHasFocus()); view.focus();
            assertTrue(states.get(states.size() - 1).viewHasFocus());
            AtomicInteger replaced = new AtomicInteger();
            var replacement = new net.gamatron.ujr.api.listener.UltralightEditorListener() {
                @Override public void onUpdateComposition(UltralightView caller) { replaced.incrementAndGet(); }
            };
            view.setEditorListener(new net.gamatron.ujr.api.listener.UltralightEditorListener() {
                @Override public void onUpdateComposition(UltralightView caller) { caller.setEditorListener(replacement); }
            });
            assertTrue(view.setComposition("one", null, new net.gamatron.ujr.api.editor.CompositionRange(3, 3)));
            assertSame(replacement, view.editorListener());
            assertTrue(view.setComposition("two", null, new net.gamatron.ujr.api.editor.CompositionRange(3, 3))); assertTrue(replaced.get() > 0);
            view.cancelComposition();
            view.setEditorListener(new net.gamatron.ujr.api.listener.UltralightEditorListener() {
                @Override public void onUpdateComposition(UltralightView caller) { throw new IllegalStateException("Editor callback failure"); }
            });
            assertEquals("Editor callback failure", assertThrows(IllegalStateException.class,
                () -> view.setComposition("fail", null, new net.gamatron.ujr.api.editor.CompositionRange(4, 4))).getMessage());
            view.setEditorListener(null); assertNull(view.editorListener()); view.cancelComposition();
            assertThrows(IllegalArgumentException.class, () -> view.compositionCharacterBounds(-1));
            view.evaluateScript("document.getElementById('edit').blur()"); assertNull(view.selectionOffsets());
        }
    }

    private static void verifyPageScriptHandles(UltralightRenderer renderer) throws Exception {
        try (var disabled = renderer.createView(120, 80, new UltralightViewConfigBuilder().enableJavascript(false).build())) {
            load(renderer, disabled, "<body>Disabled</body>");
            assertNull(disabled.jsContext());
            try (var document = disabled.domDocument()) { assertNull(document.getJSContext()); }
        }
        try (var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().enableJavascript(true).build());
             var other = renderer.createView(120, 80, new UltralightViewConfigBuilder().enableJavascript(true).build())) {
            load(renderer, view, "<body><button id='bridge'>Before</button></body>");
            load(renderer, other, "<body>Other page</body>");
            try (var document = view.domDocument(); var context = view.jsContext(); var fromDocument = document.getJSContext();
                 var element = document.getElementById("bridge"); var value = element.getJSValue(context);
                 var global = context.getGlobalObject(); var wrongContext = other.jsContext()) {
                assertNotNull(context); assertTrue(context.isAlive()); assertTrue(fromDocument.isAlive());
                AtomicInteger rawCalls = new AtomicInteger();
                assertTrue(context.withJSContextRef(address -> { assertNotEquals(0, address); rawCalls.incrementAndGet(); }));
                assertEquals(1, rawCalls.get());
                assertEquals("raw context callback failure", assertThrows(IllegalStateException.class,
                    () -> context.withJSContextRef(address -> { throw new IllegalStateException("raw context callback failure"); })).getMessage());
                assertNotNull(value); assertTrue(value.isAlive()); assertNull(element.getJSValue(wrongContext));
                try (var roundTrip = value.asElement()) {
                    assertNotNull(roundTrip); roundTrip.setTextContent("Žluťoučký 🐎");
                    assertEquals("Žluťoučký 🐎", element.getTextContent());
                }
                try (var result = context.evaluate("document.getElementById('bridge').textContent", "bridge.js")) {
                    assertEquals("Žluťoučký 🐎", result.toScriptString()); assertNull(result.asElement());
                }
                try (var text = context.createValueString("A\0🐎"); var retained = text.retain()) {
                    assertEquals("A\0🐎", retained.toScriptString());
                    assertTrue(global.setProperty("javaText", text, 0)); assertTrue(global.hasProperty("javaText"));
                    try (var read = context.evaluate("javaText", "bridge.js")) { assertEquals("A\0🐎", read.toScriptString()); }
                    var required = text.getUTF8(0); assertFalse(required.success()); assertEquals(6, required.length());
                    var bytes = text.getUTF8(6); assertTrue(bytes.success());
                    assertArrayEquals("A\0🐎".getBytes(java.nio.charset.StandardCharsets.UTF_8), bytes.bytes());
                }
                try (var number = context.createValueNumber(42); var booleanValue = context.createValueBoolean(false);
                     var json = context.createValueFromJSON("{\"horse\":\"🐎\",\"count\":7}")) {
                    assertEquals(DomJSType.NUMBER, number.getType()); assertEquals(DomJSType.BOOLEAN, booleanValue.getType());
                    assertTrue(global.setProperty("immutable", number, DomJSPropertyAttributes.READ_ONLY));
                    try (var unchanged = context.evaluate("immutable = 99; immutable", "flags.js")) { assertEquals(42.0, unchanged.toNumber()); }
                    assertEquals(42.0, number.toNumber()); assertTrue(booleanValue.toBoolean().success());
                    assertFalse(booleanValue.toBoolean().value()); assertEquals("{\"horse\":\"🐎\",\"count\":7}", json.toJSON(0));
                    try (var count = json.getProperty("count")) { assertEquals(7.0, count.toNumber()); }
                    var fields = json.getProperties(new String[]{"horse", "count", "missing"});
                    try (var horse = fields[0]; var count = fields[1]; var missing = fields[2]) {
                        assertEquals("🐎", horse.toScriptString()); assertEquals(7.0, count.toNumber()); assertEquals("undefined", missing.toScriptString());
                    }
                    try (var entries = json.getOwnEntries(8)) {
                        assertEquals(2, entries.totalCount());
                        assertArrayEquals(new String[]{"horse", "count"}, entries.names());
                        var values = entries.values(); assertEquals("🐎", values[0].toScriptString()); assertEquals(7.0, values[1].toNumber());
                    }
                    try (var entries = json.getOwnEntries(1)) { assertEquals(2, entries.totalCount()); assertEquals(1, entries.values().length); }
                    try (var entries = json.getOwnEntries(0)) { assertEquals(2, entries.totalCount()); assertEquals(0, entries.values().length); }
                }
                try (var first = context.createValueNumber(20); var second = context.createValueNumber(22);
                     var array = context.createArray(new DomJSValue[]{first, second});
                     var function = context.evaluate("(function(a,b) {return a+b})", "call.js");
                     var sum = function.call(null, new DomJSValue[]{first, second});
                     var object = context.createObjectWithProperties(new String[]{"horse", "count"}, new DomJSValue[]{array, sum})) {
                    assertTrue(array.isArray()); assertTrue(function.isCallable()); assertEquals(42.0, sum.toNumber());
                    try (var item = array.getPropertyAtIndex(1); var count = object.getProperty("count")) {
                        assertEquals(22.0, item.toNumber()); assertEquals(42.0, count.toNumber());
                    }
                    assertThrows(RuntimeException.class, () -> context.createObjectWithProperties(new String[]{"only"}, new DomJSValue[]{}));
                    try (var foreignGlobal = wrongContext.getGlobalObject()) {
                        assertThrows(DomJSException.class, () -> global.setProperty("other", foreignGlobal, 0));
                    }
                }
                DomJSException error = assertThrows(DomJSException.class,
                    () -> context.evaluate("throw new TypeError('script failure 🐎')", "interop.js"));
                assertEquals("script failure 🐎", error.getMessage()); assertTrue(error.sourceURL().endsWith("interop.js"));
                assertEquals(DomJSErrorType.TYPE_ERROR, error.type());
                assertTrue(error.line() > 0); assertFalse(error.scriptStack().isEmpty());
                assertThrows(DomJSException.class, () -> context.createValueFromJSON("{broken"));
                DomJSErrorDetails copied;
                try (var errorValue = context.evaluate("new RangeError('copied detail')", "details.js")) {
                    copied = errorValue.getErrorDetails(); assertEquals("copied detail", copied.message());
                }
                try (var throwingGetter = context.evaluate("({a: 1, get b() {throw new Error('batch failure')}})", "getters.js")) {
                    assertEquals("batch failure", assertThrows(DomJSException.class, () -> throwingGetter.getProperties(new String[]{"a", "b"})).getMessage());
                    assertEquals("batch failure", assertThrows(DomJSException.class, () -> throwingGetter.getOwnEntries(8)).getMessage());
                }
                try (var object = context.evaluate("({valueOf() {throw new Error('coercion failure')}})", "interop.js")) {
                    assertEquals("coercion failure", assertThrows(DomJSException.class, object::toNumber).getMessage());
                }
                AtomicReference<Throwable> wrongThread = new AtomicReference<>();
                Thread worker = new Thread(() -> { try { context.evaluate("1", "worker.js"); } catch (Throwable failure) { wrongThread.set(failure); } });
                worker.start(); worker.join(5000); assertFalse(worker.isAlive()); assertInstanceOf(IllegalStateException.class, wrongThread.get());
                try (var alias = context.retain()) { assertTrue(alias.isAlive()); }
                AtomicReference<DomJSCall> savedCall = new AtomicReference<>();
                AtomicReference<DomJSValue> retainedArgument = new AtomicReference<>();
                try (var function = context.createFunction("javaAdd", call -> {
                    savedCall.set(call); retainedArgument.set(call.arguments()[0].retain());
                    try (var nested = call.context().evaluate("6 * 7", "nested.js")) { assertEquals(42.0, nested.toNumber()); }
                    return call.context().createValueNumber(call.arguments()[0].toNumber() + call.arguments()[1].toNumber());
                })) { assertTrue(global.setProperty("javaAdd", function, 0)); }
                try (var sum = context.evaluate("javaAdd(20,22)", "callback.js")) { assertEquals(42.0, sum.toNumber()); }
                assertTrue(savedCall.get().context().isClosed()); assertTrue(savedCall.get().arguments()[0].isClosed());
                assertThrows(IllegalStateException.class, savedCall.get().context()::getGlobalObject);
                assertEquals(20.0, retainedArgument.get().toNumber());
                try (var argument = retainedArgument.get()) { assertTrue(argument.isAlive()); }
                try (var function = context.createFunction("javaFailure", call -> { throw new IllegalStateException("Java callback failure"); })) {
                    assertTrue(global.setProperty("javaFailure", function, 0));
                    assertEquals("Java callback failure", assertThrows(IllegalStateException.class,
                        () -> context.evaluate("javaFailure()", "callback.js")).getMessage());
                }
                try (var function = context.createFunction("javaThrow", call -> { throw new DomJSThrow(call.context().createValueString("script thrown 🐎")); })) {
                    assertTrue(global.setProperty("javaThrow", function, 0));
                    try (var caught = context.evaluate("try {javaThrow()} catch(e) {e}", "callback.js")) { assertEquals("script thrown 🐎", caught.toScriptString()); }
                    assertEquals("script thrown 🐎", assertThrows(DomJSException.class, () -> function.call(null, new DomJSValue[]{})).getMessage());
                }
                try (var function = context.createFunction("javaUndefined", call -> null);
                     var undefined = function.call(null, new DomJSValue[]{})) { assertEquals("undefined", undefined.toScriptString()); }
                try (var typed = context.evaluate("new Uint16Array(3)", "typed.js"); var buffer = context.evaluate("new ArrayBuffer(7)", "typed.js")) {
                    assertEquals(3, typed.getTypedArrayLength()); assertEquals(7, buffer.getArrayBufferByteLength());
                }
                load(renderer, view, "<body>New page</body>");
                assertFalse(context.isAlive()); assertFalse(value.isAlive()); assertNull(value.asElement());
                assertEquals(DomJSType.INVALID, value.getType());
                assertNull(context.evaluate("1", "gone.js")); assertNull(value.toNumber());
                assertNull(value.toScriptString());
                assertNull(value.getErrorDetails()); assertFalse(value.getUTF8(32).success());
                assertNull(value.getProperties(new String[]{"id"})); assertNull(value.getOwnEntries(8));
                assertFalse(context.withJSContextRef(address -> fail("Gone context must not call the consumer")));
                assertEquals("copied detail", copied.message());
                assertEquals("script failure 🐎", error.getMessage());
                try (var fresh = view.jsContext(); var result = fresh.evaluate("6 * 7", "fresh.js")) { assertEquals(42.0, result.toNumber()); }
            }
        }
    }

    private static void verifyBitmapEncoding() throws Exception {
        var formats=UlBitmapFormat.values();
        for(var format:formats) {
            var info=net.gamatron.ujr.api.bitmap.UltralightBitmap.formatInfo(format);
            assertEquals(format.blockWidth(),info.blockWidth()); assertEquals(format.blockHeight(),info.blockHeight()); assertEquals(format.blockBytes(),info.blockBytes());
            assertEquals(format.isCompressed(),net.gamatron.ujr.api.bitmap.UltralightBitmap.isCompressedFormat(format));
        }
        assertEquals(16384,net.gamatron.ujr.api.bitmap.UltralightBitmap.maxDimension());
        assertThrows(NullPointerException.class,()->net.gamatron.ujr.api.bitmap.UltralightBitmap.formatInfo(null));
        assertThrows(IllegalArgumentException.class,()->new net.gamatron.ujr.api.bitmap.UltralightBitmap(-1,1,UlBitmapFormat.BGRA8_UNORM_SRGB));
        assertThrows(IllegalArgumentException.class,()->new net.gamatron.ujr.api.bitmap.UltralightBitmap(16385,1,UlBitmapFormat.BGRA8_UNORM_SRGB));
        try(var block=new net.gamatron.ujr.api.bitmap.UltralightBitmap(4,4,UlBitmapFormat.BC1_UNORM)) {
            assertTrue(block.isCompressed()); assertEquals(0,block.bpp()); assertEquals(8,block.rowBytes()); assertEquals(8,block.size());
        }
        var bitmap=new net.gamatron.ujr.api.bitmap.UltralightBitmap(2,1,UlBitmapFormat.BGRA8_UNORM_SRGB);
        try {
            assertFalse(bitmap.isCompressed());
            try(var pixels=bitmap.lockPixels()) {
                var bytes=pixels.asByteBuffer();
                // Opaque red and half-alpha premultiplied blue.
                bytes.put(0,(byte)0).put(1,(byte)0).put(2,(byte)255).put(3,(byte)255);
                bytes.put(4,(byte)128).put(5,(byte)0).put(6,(byte)0).put(7,(byte)128);
            }
            try(var straight=bitmap.encodePNG();var premultiplied=bitmap.encodePNG(true,false);var bgra=bitmap.encodePNG(false,false)) {
                assertNotNull(straight); assertNotNull(premultiplied); assertNotNull(bgra);
                bitmap.close(); // Encoded bytes own their storage independently.
                var image=decodePNG(straight); assertEquals(2,image.getWidth()); assertEquals(1,image.getHeight());
                assertEquals(0xffff0000,image.getRGB(0,0)); assertEquals(0x800000ff,image.getRGB(1,0));
                assertEquals(0x80000080,decodePNG(premultiplied).getRGB(1,0));
                assertEquals(0xff0000ff,decodePNG(bgra).getRGB(0,0));
                straight.close(); assertThrows(IllegalStateException.class,straight::asByteBuffer);
                assertThrows(IllegalStateException.class,bitmap::encodePNG); assertThrows(IllegalStateException.class,bitmap::isCompressed);
            }
        } finally { bitmap.close(); }
    }
    private static java.awt.image.BufferedImage decodePNG(UltralightBuffer encoded) throws IOException {
        var bytes=encoded.asByteBuffer().duplicate(); var copied=new byte[bytes.remaining()]; bytes.get(copied);
        assertTrue(copied.length>8); assertArrayEquals(new byte[]{(byte)137,80,78,71,13,10,26,10},java.util.Arrays.copyOf(copied,8));
        var image=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(copied)); assertNotNull(image); return image;
    }

    private static void verifyImageSources(UltralightPlatform platform, UltralightRenderer renderer, java.util.List<PaddedSurface> surfaces) throws Exception {
        String id = "sdk2-custom";
        assertNull(platform.getImageSource(id));
        // Registry operations preserve Unicode; imgsrc decoding is separately checked by the native SDK probe.
        try (var unicodeBitmap = new net.gamatron.ujr.api.bitmap.UltralightBitmap(1,1,UlBitmapFormat.BGRA8_UNORM_SRGB);
             var unicodeSource = net.gamatron.ujr.api.image.UltralightImageSource.fromBitmap(unicodeBitmap)) {
            platform.addImageSource("registry-🐎",unicodeSource);
            try (var found = platform.getImageSource("registry-🐎")) { assertEquals(1,found.width()); }
            platform.removeImageSource("registry-🐎"); assertNull(platform.getImageSource("registry-🐎"));
        }
        try (var bitmap = new net.gamatron.ujr.api.bitmap.UltralightBitmap(4,4,UlBitmapFormat.BGRA8_UNORM_SRGB);
             var source = net.gamatron.ujr.api.image.UltralightImageSource.fromBitmap(bitmap);
             var view = renderer.createView(20,20,new UltralightViewConfigBuilder().enableJavascript(false).build())) {
            fillImage(bitmap,0xffff0000); assertEquals(4,source.width()); assertEquals(4,source.height()); assertEquals(0,source.textureId());
            platform.addImageSource(id,source);
            try (var retained = platform.getImageSource(id); var pixels = retained.bitmap()) {
                source.close(); bitmap.close(); assertTrue(source.isClosed());
                assertThrows(IllegalStateException.class,source::invalidate);
                assertEquals(4,retained.width()); assertEquals(4,pixels.width());
                var wrongThread = new AtomicReference<Throwable>();
                var thread = new Thread(() -> { try { retained.width(); } catch(Throwable failure) { wrongThread.set(failure); } });
                thread.start(); thread.join(); assertInstanceOf(IllegalStateException.class,wrongThread.get());
                load(renderer,view,"<style>body{margin:0;background:white}img{display:block;width:16px;height:16px;image-rendering:pixelated}</style><img src='file:///sdk2-test.imgsrc'>");
                var surface = surfaces.get(surfaces.size()-1);
                awaitImagePixel(renderer,view,surface,0xffff0000);
                fillImage(pixels,0xff0000ff); retained.invalidate(); awaitImagePixel(renderer,view,surface,0xff0000ff);
                // A texture-backed source uses its bitmap on a CPU view. uint32 texture IDs retain all bits.
                var uv = new net.gamatron.ujr.api.math.FloatRect(.1f,.2f,.8f,.9f);
                try (var replacementBitmap = new net.gamatron.ujr.api.bitmap.UltralightBitmap(4,4,UlBitmapFormat.BGRA8_UNORM_SRGB);
                     var replacement = net.gamatron.ujr.api.image.UltralightImageSource.fromTexture(4,4,0xffffffffL,uv,replacementBitmap)) {
                    fillImage(replacementBitmap,0xff00ff00); assertEquals(0xffffffffL,replacement.textureId()); assertEquals(uv,replacement.textureUV());
                    platform.removeImageSource(id); platform.addImageSource(id,replacement);
                    try (var registered = platform.getImageSource(id)) { assertEquals(0xffffffffL,registered.textureId()); }
                    load(renderer,view,"<style>body{margin:0;background:white}img{display:block;width:16px;height:16px}</style><img src='file:///sdk2-test.imgsrc?generation=2'>");
                    awaitImagePixel(renderer,view,surface,0xff00ff00);
                    assertEquals(0,retained.textureId()); // Previously acquired references remain independent.
                    platform.removeImageSource(id); assertNull(platform.getImageSource(id)); assertEquals(4,replacement.width());
                    platform.removeImageSource(id); // Missing removal is harmless.
                }
                load(renderer,view,"<body>Image released</body>");
                fillImage(pixels,0xffffffff); retained.invalidate();
                surface.checkPadding();
            }
            try (var texture = net.gamatron.ujr.api.image.UltralightImageSource.fromTexture(8,9,17,new net.gamatron.ujr.api.math.FloatRect(0,0,1,1),null)) {
                assertNull(texture.bitmap()); assertEquals(8,texture.width()); assertEquals(9,texture.height());
            }
            assertThrows(IllegalArgumentException.class,()->platform.addImageSource("bad\nidentifier",source));
            assertThrows(IllegalArgumentException.class,()->net.gamatron.ujr.api.image.UltralightImageSource.fromTexture(0,1,1,new net.gamatron.ujr.api.math.FloatRect(0,0,1,1),null));
        } finally { platform.removeImageSource(id); }
    }
    private static void fillImage(net.gamatron.ujr.api.bitmap.UltralightBitmap bitmap,int argb) {
        try (var lock = bitmap.lockPixels()) {
            var data = lock.asByteBuffer();
            for (int y=0;y<bitmap.height();y++) for(int x=0;x<bitmap.width();x++) {
                int offset = Math.toIntExact(y*bitmap.rowBytes()+x*4);
                data.put(offset,(byte)argb); data.put(offset+1,(byte)(argb>>>8)); data.put(offset+2,(byte)(argb>>>16)); data.put(offset+3,(byte)(argb>>>24));
            }
        }
    }
    private static void awaitImagePixel(UltralightRenderer renderer,UltralightView view,PaddedSurface surface,int expected) throws Exception {
        long deadline = System.nanoTime()+5_000_000_000L;
        do { paint(renderer,view); if(surface.pixel(8,8)==expected) return; } while(System.nanoTime()<deadline);
        assertEquals(expected,surface.pixel(8,8),"ImageSource framebuffer pixel");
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
