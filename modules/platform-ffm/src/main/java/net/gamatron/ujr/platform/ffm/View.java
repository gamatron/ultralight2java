package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.dom.DomDocument;
import net.gamatron.ujr.api.dom.DomJSContext;
import net.gamatron.ujr.api.event.*;
import net.gamatron.ujr.api.config.UlEditorCommand;
import net.gamatron.ujr.api.gpu.UltralightRenderTarget;
import net.gamatron.ujr.api.javascript.JavaScriptException;
import net.gamatron.ujr.api.listener.*;
import net.gamatron.ujr.api.surface.UltralightSurface;
import net.gamatron.ujr.core.platform.abstraction.UlView;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSGlobalContext;

import static java.lang.foreign.ValueLayout.*;
import static net.gamatron.ujr.platform.ffm.Native.*;

final class View extends Resource implements UlView {
    private static final MethodHandle GET_WIDTH = bind("ulViewGetWidth", JAVA_INT, ADDRESS);
    private static final MethodHandle GET_HEIGHT = bind("ulViewGetHeight", JAVA_INT, ADDRESS);
    private static final MethodHandle GET_DEVICE_SCALE = bind("ulViewGetDeviceScale", JAVA_DOUBLE, ADDRESS);
    private static final MethodHandle IS_ACCELERATED = bind("ulViewIsAccelerated", JAVA_BOOLEAN, ADDRESS);
    private static final MethodHandle IS_SETTLED = bind("ulViewIsSettled", JAVA_BOOLEAN, ADDRESS);
    private static final MethodHandle IS_VISIBLE = bind("ulViewIsVisible", JAVA_BOOLEAN, ADDRESS);
    private static final MethodHandle SET_VISIBLE = bind("ulViewSetVisible", null, ADDRESS, JAVA_BOOLEAN);
    private static final MethodHandle SET_NEEDS_PAINT = bind("ulViewSetNeedsPaint", null, ADDRESS, JAVA_BOOLEAN);
    private static final MethodHandle NEEDS_PAINT = bind("ulViewGetNeedsPaint", JAVA_BOOLEAN, ADDRESS);
    private final Renderer renderer;
    private final Callbacks callbacks;
    private final java.util.Set<String> registered = new java.util.HashSet<>();
    private UltralightLoadListener load;
    private UltralightViewListener listener;
    private Surface surface;

    View(Renderer renderer, MemorySegment value) {
        super(renderer.platform, value, "ulDestroyView");
        this.renderer = renderer;
        callbacks = new Callbacks(platform.failure);
    }

    @Override void beforeDestroy() {
        if (surface != null) surface.unlock();
        for (String name : registered) run("ulViewSet" + name + "Callback", handle(), NULL, NULL, NULL);
    }
    @Override void afterDestroy() {
        renderer.children.remove(this);
        callbacks.close();
    }

    @Override public DomJSContext jsContext() { return FfmDomJSContext.wrap(ptr("ulViewGetJSContext", handle())); }
    @Override public DomDocument domDocument() { return FfmDomDocument.wrap(ptr("ulViewGetDOMDocument", handle())); }
    @Override public String url() { return read(ptr("ulViewGetURL", handle())); }
    @Override public String title() { return read(ptr("ulViewGetTitle", handle())); }
    @Override public long width() {
        try { return Integer.toUnsignedLong((int) GET_WIDTH.invokeExact(handle())); }
        catch (Throwable t) { throw failure(t); }
    }
    @Override public long height() {
        try { return Integer.toUnsignedLong((int) GET_HEIGHT.invokeExact(handle())); }
        catch (Throwable t) { throw failure(t); }
    }
    @Override public double deviceScale() {
        try { return (double) GET_DEVICE_SCALE.invokeExact(handle()); }
        catch (Throwable t) { throw failure(t); }
    }
    @Override public void setDeviceScale(double scale) { run("ulViewSetDeviceScale", handle(), scale); }
    @Override public boolean isAccelerated() {
        try { return (boolean) IS_ACCELERATED.invokeExact(handle()); }
        catch (Throwable t) { throw failure(t); }
    }
    @Override public boolean isTransparent() { return bool("ulViewIsTransparent", handle()); }
    @Override public boolean isLoading() { return bool("ulViewIsLoading", handle()); }
    @Override public boolean isSettled() {
        try { return (boolean) IS_SETTLED.invokeExact(handle()); }
        catch (Throwable t) { throw failure(t); }
    }
    @Override public boolean isVisible() {
        try { return (boolean) IS_VISIBLE.invokeExact(handle()); }
        catch (Throwable t) { throw failure(t); }
    }
    @Override public void setVisible(boolean visible) {
        try { SET_VISIBLE.invokeExact(handle(), visible); } catch (Throwable t) { throw failure(t); }
    }
    @Override public long displayId() { return Integer.toUnsignedLong(integer("ulViewGetDisplayId", handle())); }
    @Override public void setDisplayId(long id) { run("ulViewSetDisplayId", handle(), Config.uint(id)); }
    @Override public UltralightRenderTarget renderTarget() { return Gpu.target(handle()); }
    @Override public UltralightSurface surface() {
        if (isAccelerated()) return null;
        if (surface == null) surface = new Surface(this);
        return surface;
    }
    @Override public void loadHTML(String html, String url, boolean history) {
        try (var arena = Arena.ofConfined()) {
            run("ulViewLoadHTMLWithParams", handle(), string(arena, html), string(arena, url), history);
            platform.rethrow();
        }
    }
    @Override public void loadURL(String url) {
        try (var arena = Arena.ofConfined()) {
            run("ulViewLoadURL", handle(), string(arena, url));
            platform.rethrow();
        }
    }
    @Override public void resize(long w, long h) {
        if (surface != null) surface.checkUnlocked();
        run("ulViewResize", handle(), Config.uint(w), Config.uint(h));
    }
    @Override public void resize(long w, long h, double scale) {
        if (surface != null) surface.checkUnlocked();
        run("ulViewResizeWithScale", handle(), Config.uint(w), Config.uint(h), scale);
    }
    @Override public boolean canExecuteEditingCommand(UlEditorCommand command) {
        return bool("ulEditorCanExecute", ptr("ulViewGetEditor", handle()), command.ordinal());
    }
    @Override public boolean executeEditingCommand(UlEditorCommand command) {
        boolean result = bool("ulEditorExecute", ptr("ulViewGetEditor", handle()), command.ordinal());
        platform.rethrow();
        return result;
    }
    @Override public JSCJSGlobalContext lockJSContext() { throw new UnsupportedOperationException("FFM JavaScriptCore"); }
    @Override public String evaluateScript(String script) throws JavaScriptException {
        try (var arena = Arena.ofConfined()) {
            var error = arena.allocate(ADDRESS);
            // Both output strings belong to the view until the next evaluation.
            String result = read(ptr("ulViewEvaluateScript", handle(), string(arena, script), error));
            String message = read(error.get(ADDRESS, 0));
            platform.rethrow();
            if (!message.isEmpty()) throw new JavaScriptException(message);
            return result;
        }
    }
    @Override public boolean canGoBack() { return bool("ulViewCanGoBack", handle()); }
    @Override public boolean canGoForward() { return bool("ulViewCanGoForward", handle()); }
    @Override public void goBack() { run("ulViewGoBack", handle()); }
    @Override public void goForward() { run("ulViewGoForward", handle()); }
    @Override public void goToHistoryOffset(int offset) { run("ulViewGoToHistoryOffset", handle(), offset); }
    @Override public void reload() { run("ulViewReload", handle()); }
    @Override public void stop() { run("ulViewStop", handle()); }
    @Override public void focus() { run("ulViewFocus", handle()); }
    @Override public void unfocus() { run("ulViewUnfocus", handle()); }
    @Override public boolean hasFocus() { return bool("ulViewHasFocus", handle()); }
    @Override public boolean hasInputFocus() { return bool("ulViewHasInputFocus", handle()); }
    @Override public void setNeedsPaint(boolean value) {
        try { SET_NEEDS_PAINT.invokeExact(handle(), value); } catch (Throwable t) { throw failure(t); }
    }
    @Override public boolean needsPaint() {
        try { return (boolean) NEEDS_PAINT.invokeExact(handle()); }
        catch (Throwable t) { throw failure(t); }
    }
    @Override public void createLocalInspectorView() { run("ulViewCreateLocalInspectorView", handle()); }

    private static final MethodHandle CREATE_MOUSE = bind("ulCreateMouseEvent", ADDRESS,
            JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT);
    private static final MethodHandle CREATE_SCROLL = bind("ulCreateScrollEvent", ADDRESS,
            JAVA_INT, JAVA_INT, JAVA_INT);
    private static final MethodHandle CREATE_KEY = bind("ulCreateKeyEvent", ADDRESS,
            JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT, ADDRESS, ADDRESS, JAVA_BOOLEAN, JAVA_BOOLEAN, JAVA_BOOLEAN);
    private static final MethodHandle FIRE_MOUSE = bind("ulViewFireMouseEvent", null, ADDRESS, ADDRESS);
    private static final MethodHandle FIRE_SCROLL = bind("ulViewFireScrollEvent", null, ADDRESS, ADDRESS);
    private static final MethodHandle FIRE_KEY = bind("ulViewFireKeyEvent", null, ADDRESS, ADDRESS);
    private static final MethodHandle DESTROY_MOUSE = bind("ulDestroyMouseEvent", null, ADDRESS);
    private static final MethodHandle DESTROY_SCROLL = bind("ulDestroyScrollEvent", null, ADDRESS);
    private static final MethodHandle DESTROY_KEY = bind("ulDestroyKeyEvent", null, ADDRESS);

    private void fire(MemorySegment view, MemorySegment event, MethodHandle send, MethodHandle destroy) throws Throwable {
        try {
            send.invokeExact(view, event);
            platform.rethrow();
        } finally {
            destroy.invokeExact(event);
        }
    }

    @Override public void fireMouseEvent(UlMouseEvent e) {
        try {
            fire(handle(), (MemorySegment) CREATE_MOUSE.invokeExact(e.type.ordinal(), e.x, e.y, e.button.ordinal()),
                    FIRE_MOUSE, DESTROY_MOUSE);
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    @Override public void fireScrollEvent(UlScrollEvent e) {
        try {
            fire(handle(), (MemorySegment) CREATE_SCROLL.invokeExact(e.type.ordinal(), e.deltaX, e.deltaY),
                    FIRE_SCROLL, DESTROY_SCROLL);
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    @Override public void fireKeyEvent(UlKeyEvent e) {
        try (var arena = Arena.ofConfined()) {
            int modifiers = 0;
            if (e.modifiers != null) for (var m : e.modifiers) modifiers |= 1 << m.ordinal();
            var text = string(arena, e.text == null ? "" : e.text);
            var unmodified = string(arena, e.unmodifiedText == null ? "" : e.unmodifiedText);
            fire(handle(), (MemorySegment) CREATE_KEY.invokeExact(e.type.ordinal(), modifiers, e.virtualKeyCode,
                    e.nativeKeyCode, text, unmodified, e.isKeypad, e.isAutoRepeat, e.isSystemKey),
                    FIRE_KEY, DESTROY_KEY);
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    private void listen(String name, java.util.function.Consumer<Object[]> action, MemoryLayout... params) {
        if (!registered.add(name)) return;
        var layouts = new MemoryLayout[params.length + 2];
        layouts[0] = layouts[1] = ADDRESS;
        System.arraycopy(params, 0, layouts, 2, params.length);
        var stub = callbacks.stub(a -> { action.accept(a); return null; }, null, layouts);
        run("ulViewSet" + name + "Callback", handle(), stub, NULL, NULL);
    }

    @Override public UltralightLoadListener loadListener() { handle(); return load; }
    @Override public void setLoadListener(UltralightLoadListener value) {
        handle();
        load = value;
        var view = new UltralightView(this);
        for (String event : new String[]{"BeginLoading", "FinishLoading", "DOMReady", "WindowObjectReady"}) {
            listen(event, a -> {
                if (load == null) return;
                long id = (long) a[2];
                boolean main = (boolean) a[3];
                String url = read((MemorySegment) a[4]);
                switch (event) {
                    case "BeginLoading" -> load.onBeginLoading(view, id, main, url);
                    case "FinishLoading" -> load.onFinishLoading(view, id, main, url);
                    case "DOMReady" -> load.onDOMReady(view, id, main, url);
                    case "WindowObjectReady" -> load.onWindowObjectReady(view, id, main, url);
                }
            }, JAVA_LONG, JAVA_BOOLEAN, ADDRESS);
        }
        listen("FailLoading", a -> {
            if (load != null) load.onFailLoading(view, (long) a[2], (boolean) a[3], read((MemorySegment) a[4]),
                    read((MemorySegment) a[5]), read((MemorySegment) a[6]), (int) a[7]);
        }, JAVA_LONG, JAVA_BOOLEAN, ADDRESS, ADDRESS, ADDRESS, JAVA_INT);
        listen("UpdateHistory", _ -> { if (load != null) load.onUpdateHistory(view); });
        listen("PageSettled", a -> { if (load != null) load.onPageSettled(view, read((MemorySegment) a[2])); }, ADDRESS);
    }

    @Override public UltralightViewListener viewListener() { handle(); return listener; }
    @Override public void setViewListener(UltralightViewListener value) {
        handle();
        listener = value;
        var view = new UltralightView(this);
        listen("ChangeTitle", a -> { if (listener != null) listener.onChangeTitle(view, read((MemorySegment) a[2])); }, ADDRESS);
        listen("ChangeURL", a -> { if (listener != null) listener.onChangeURL(view, read((MemorySegment) a[2])); }, ADDRESS);
        listen("ChangeTooltip", a -> { if (listener != null) listener.onChangeTooltip(view, read((MemorySegment) a[2])); }, ADDRESS);
        listen("RequestClose", _ -> { if (listener != null) listener.onRequestClose(view); });
        listen("AddConsoleMessage", a -> {
            if (listener != null) listener.onAddConsoleMessage(view, UlMessageSource.values()[(int) a[2]],
                    UlMessageLevel.values()[(int) a[3]], read((MemorySegment) a[4]), Integer.toUnsignedLong((int) a[5]),
                    Integer.toUnsignedLong((int) a[6]), read((MemorySegment) a[7]));
        }, JAVA_INT, JAVA_INT, ADDRESS, JAVA_INT, JAVA_INT, ADDRESS);
        listen("ChangeCursor", a -> {
            if (listener != null) listener.onChangeCursor(view, net.gamatron.ujr.api.cursor.UlCursor.values()[(int) a[2]]);
        }, JAVA_INT);
    }
}
