package net.gamatron.ujr.platform.ffm;

import java.io.IOException;
import java.lang.foreign.*;
import java.util.concurrent.atomic.AtomicReference;
import net.gamatron.ujr.api.clipboard.UltralightClipboard;
import net.gamatron.ujr.api.config.UlConfig;
import net.gamatron.ujr.api.dom.DomColor;
import net.gamatron.ujr.api.font.*;
import net.gamatron.ujr.api.filesystem.UltralightFilesystem;
import net.gamatron.ujr.api.gpu.UltralightGPUDriver;
import net.gamatron.ujr.api.logger.*;
import net.gamatron.ujr.api.surface.UltralightSurfaceFactory;
import net.gamatron.ujr.core.platform.abstraction.*;
import net.gamatron.ujr.core.util.RendererCallbackScope;

import static java.lang.foreign.ValueLayout.*;
import static net.gamatron.ujr.platform.ffm.Native.*;

final class Platform implements UlPlatform, AutoCloseable {
    private final Thread owner = Thread.currentThread();
    final AtomicReference<Throwable> failure = new AtomicReference<>();
    private final Callbacks callbacks = new Callbacks(failure);
    private UltralightFilesystem filesystem;
    private UltralightLogger logger;
    private Gpu gpu;
    private UltralightFontLoader fonts;
    private UltralightClipboard clipboard;
    private Renderer renderer;
    private MemorySegment config = NULL;
    private boolean closed;

    void check() {
        if (closed || Thread.currentThread() != owner) throw new IllegalStateException("Inactive renderer thread");
    }

    void rethrow() {
        Throwable t = failure.getAndSet(null);
        if (t != null) throw failure(t);
    }

    private void configure() {
        check();
        RendererCallbackScope.checkCanDestroy();
        if (renderer != null) throw new IllegalStateException("Configure the platform before creating a renderer");
    }

    @Override public String version() { return ptr("ulVersionString").reinterpret(256).getString(0); }
    @Override public DomColor parseColor(String css) { return Colors.parse(css); }
    @Override public String colorToHexString(DomColor color) { return Colors.hex(color); }

    @Override public void setConfig(UlConfig settings) {
        configure();
        var replacement = Config.create(settings);
        if (config.address() != 0) run("ulDestroyConfig", config);
        config = replacement;
    }

    private static MemorySegment font(UltralightFontSource source) {
        if (source == null) return NULL;
        try (var scope = Arena.ofConfined()) {
            if (!source.isInMemory()) {
                return ptr("ulFontFileCreateFromFilePathWithFaceIndex", string(scope, source.filePath()), source.faceIndex());
            }
            var bytes = scope.allocateFrom(JAVA_BYTE, source.bytes());
            var buffer = ptr("ulCreateBufferFromCopy", bytes, bytes.byteSize());
            try {
                return ptr("ulFontFileCreateFromBufferWithFaceIndex", buffer, source.faceIndex());
            } finally {
                run("ulDestroyBuffer", buffer);
            }
        }
    }

    @Override public UltralightFontLoader fontLoader() { return fonts; }

    @Override public void setFontLoader(UltralightFontLoader loader) {
        configure();
        fonts = loader;
        if (loader == null) {
            Callbacks.clear("ulPlatformSetFontLoader", 3);
            return;
        }
        Callbacks.install("ulPlatformSetFontLoader",
                callbacks.stub(_ -> transfer(loader.fallbackFont()), ADDRESS),
                callbacks.stub(a -> transfer(loader.fallbackFontForCharacters(read((MemorySegment) a[0]),
                        (int) a[1], (boolean) a[2])), ADDRESS, ADDRESS, JAVA_INT, JAVA_BOOLEAN),
                callbacks.stub(a -> font(loader.load(read((MemorySegment) a[0]), (int) a[1], (boolean) a[2])),
                        ADDRESS, ADDRESS, JAVA_INT, JAVA_BOOLEAN));
    }

    @Override public void usePlatformFontLoader() {
        configure();
        fonts = null;
        run("ulEnablePlatformFontLoader");
    }

    @Override public void setGPUDriver(UltralightGPUDriver driver) {
        configure();
        var replacement = driver == null ? null : new Gpu(driver);
        if (replacement != null) replacement.install(callbacks);
        else if (gpu != null) Callbacks.clear("ulPlatformSetGPUDriver", 15);
        if (gpu != null) gpu.close();
        gpu = replacement;
    }

    @Override public void setLogger(UltralightLogger logger) {
        configure();
        this.logger = logger;
        if (logger == null) {
            Callbacks.clear("ulPlatformSetLogger", 1);
            return;
        }
        Callbacks.install("ulPlatformSetLogger", callbacks.stub(a -> {
            logger.logMessage(Config.LEVELS[(int) a[0]], read((MemorySegment) a[1]));
            return null;
        }, null, JAVA_INT, ADDRESS));
    }

    @Override public UltralightLogger getLogger() { return logger; }
    @Override public UltralightFilesystem getFilesystem() { return filesystem; }

    private static MemorySegment transfer(String text) {
        if (text == null) return NULL;
        try (var arena = Arena.ofConfined()) {
            var bytes = arena.allocateFrom(text);
            return ptr("ulCreateStringUTF8", bytes, bytes.byteSize() - 1);
        }
    }

    private MemorySegment open(String path) {
        try (var buffer = filesystem.openFile(path); var arena = Arena.ofConfined()) {
            if (buffer == null) return NULL;
            var bytes = MemorySegment.ofBuffer(buffer.asByteBuffer());
            if (!bytes.isNative()) bytes = arena.allocate(bytes.byteSize()).copyFrom(bytes);
            return ptr("ulCreateBufferFromCopy", bytes, bytes.byteSize());
        } catch (IOException unavailable) {
            return NULL;
        }
    }

    @Override public void setFilesystem(UltralightFilesystem fs) {
        configure();
        filesystem = java.util.Objects.requireNonNull(fs);
        Callbacks.install("ulPlatformSetFileSystem",
                callbacks.stub(a -> fs.fileExists(read((MemorySegment) a[0])), JAVA_BOOLEAN, ADDRESS),
                callbacks.stub(a -> transfer(fs.getFileMimeType(read((MemorySegment) a[0]))), ADDRESS, ADDRESS),
                callbacks.stub(a -> transfer(fs.getFileCharset(read((MemorySegment) a[0]))), ADDRESS, ADDRESS),
                callbacks.stub(a -> open(read((MemorySegment) a[0])), ADDRESS, ADDRESS));
    }

    @Override public void setClipboard(UltralightClipboard clipboard) {
        configure();
        this.clipboard = clipboard;
        if (clipboard == null) {
            Callbacks.clear("ulPlatformSetClipboard", 4);
            return;
        }
        Callbacks.install("ulPlatformSetClipboard", NULL,
                callbacks.stub(_ -> { clipboard.clear(); return null; }, null, ADDRESS),
                callbacks.stub(_ -> {
                    var text = clipboard.readPlainText();
                    try (var scope = Arena.ofConfined()) {
                        return text == null ? NULL : ptr("ulCreateClipboardDataFromText", string(scope, text));
                    }
                }, ADDRESS, ADDRESS),
                callbacks.stub(a -> {
                    try (var scope = Arena.ofConfined()) {
                        String text = owned(ptr("ulClipboardDataGetText", a[1], string(scope, "text/plain")));
                        clipboard.writePlainText(text);
                    }
                    return null;
                }, null, ADDRESS, ADDRESS));
    }
    @Override public UltralightClipboard getClipboard() { return clipboard; }
    @Override public void setSurfaceFactory(UltralightSurfaceFactory factory) {
        throw new UnsupportedOperationException("FFM custom surfaces");
    }
    @Override public UltralightSurfaceFactory surfaceFactory() { return null; }

    @Override public UlRenderer createRenderer() {
        configure();
        if (filesystem == null) throw new IllegalStateException("Install a filesystem first");
        if (config.address() == 0) setConfig(new UlConfig());
        renderer = new Renderer(this, ptr("ulCreateRenderer", config), gpu != null);
        rethrow();
        return renderer;
    }

    @Override public void close() {
        if (closed) return;
        check();
        RendererCallbackScope.checkCanDestroy();
        try {
            if (renderer != null) renderer.close();
        } finally {
            if (config.address() != 0) run("ulDestroyConfig", config);
            // The SDK keeps copies of the tables on the process-wide platform.
            if (gpu != null) {
                Callbacks.clear("ulPlatformSetGPUDriver", 15);
                gpu.close();
            }
            if (fonts != null) Callbacks.clear("ulPlatformSetFontLoader", 3);
            if (clipboard != null) Callbacks.clear("ulPlatformSetClipboard", 4);
            if (filesystem != null) Callbacks.clear("ulPlatformSetFileSystem", 4);
            if (logger != null) Callbacks.clear("ulPlatformSetLogger", 1);
            callbacks.close();
            closed = true;
        }
    }
}
