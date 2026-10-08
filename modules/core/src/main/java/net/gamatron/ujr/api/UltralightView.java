package net.gamatron.ujr.api;

// TODO: Fix doc comment references

import net.gamatron.ujr.api.config.UlViewConfig;
import net.gamatron.ujr.api.event.UlKeyEvent;
import net.gamatron.ujr.api.event.UlMouseEvent;
import net.gamatron.ujr.api.event.UlScrollEvent;
import net.gamatron.ujr.api.javascript.JSObject;
import net.gamatron.ujr.api.javascript.JavaScriptException;
import net.gamatron.ujr.api.javascript.JSGlobalContext;
import net.gamatron.ujr.api.filesystem.UltralightFilesystem;
import net.gamatron.ujr.api.listener.UltralightLoadListener;
import net.gamatron.ujr.api.listener.UltralightViewListener;
import net.gamatron.ujr.api.surface.UltralightSurface;
import net.gamatron.ujr.core.platform.abstraction.UlView;

/**
 * The View class is used to load and display web content.
 * <p>
 * View is an offscreen web-page container that can be used to display web-content in your
 * application.
 * <p>
 * You can load content into a View via View::LoadURL() or View::LoadHTML() and interact with it
 * via View::FireMouseEvent() and similar API.
 * <p>
 * When displaying a View, the API is different depending on whether you are using the CPU
 * renderer or the GPU renderer:
 * <p>
 * When using the CPU renderer, you would get the underlying pixel-buffer surface for a View via
 * View::surface().
 * <p>
 * When using the GPU renderer, you would get the underlying render target and texture information
 * via View::render_target().
 * <p>
 * The API is not currently thread-safe, all calls must be made on the same thread that the
 * Renderer/App was created on.
 */
public class UltralightView implements AutoCloseable {
    /** Obtain an owning DOM handle for the current page, also when JavaScript is disabled.
     * Returns null before the first document exists. Close the handle when finished.
     */
    public net.gamatron.ujr.api.dom.DomDocument domDocument() { return view.domDocument(); }
    /** Owning SDK 2 page context, or null when scripting is disabled. Close after use. */
    public net.gamatron.ujr.api.dom.DomJSContext jsContext() { return view.jsContext(); }
    /** Start/update IME text; null segments underlines the whole composition. Selection is relative to text. */
    public boolean setComposition(String text, net.gamatron.ujr.api.editor.CompositionSegment[] segments, net.gamatron.ujr.api.editor.CompositionRange selection) { return view.setComposition(text, segments, selection); }
    public net.gamatron.ujr.api.math.FloatRect caretBounds() { return view.caretBounds(); }
    public net.gamatron.ujr.api.math.FloatRect compositionBounds() { return view.compositionBounds(); }
    public net.gamatron.ujr.api.math.FloatRect compositionCharacterBounds(long index) { return view.compositionCharacterBounds(index); }
    /** Focused editable text offsets in UTF-16 code units, or null when unavailable. */
    public net.gamatron.ujr.api.editor.CompositionRange selectionOffsets() { return view.selectionOffsets(); }
    /** Active marked range in the focused editable text, or null when unavailable. */
    public net.gamatron.ujr.api.editor.CompositionRange compositionOffsets() { return view.compositionOffsets(); }
    public void setEditorListener(net.gamatron.ujr.api.listener.UltralightEditorListener listener) { view.setEditorListener(listener); }
    public net.gamatron.ujr.api.listener.UltralightEditorListener editorListener() { return view.editorListener(); }
    public void setDownloadListener(net.gamatron.ujr.api.listener.UltralightDownloadListener listener) { view.setDownloadListener(listener); }
    public net.gamatron.ujr.api.listener.UltralightDownloadListener downloadListener() { return view.downloadListener(); }
    /** Throws UnsupportedOperationException for a non-null listener with the Free SDK. */
    public void setNetworkListener(net.gamatron.ujr.api.listener.UltralightNetworkListener listener) { view.setNetworkListener(listener); }
    public net.gamatron.ujr.api.listener.UltralightNetworkListener networkListener() { return view.networkListener(); }
    /** Create navigation-surviving DOM listeners. Attach them before loading a page. */
    public net.gamatron.ujr.api.dom.DomJSAPI createJSAPI(String rootPath) { return view.createJSAPI(rootPath); }
    public net.gamatron.ujr.api.dom.DomJSClass createJSClass(String name) { return view.createJSClass(name); }
    public boolean attachJSAPI(net.gamatron.ujr.api.dom.DomJSAPI api, int flags, String... origins) { return view.attachJSAPI(api, flags, origins); }
    public void detachJSAPI(net.gamatron.ujr.api.dom.DomJSAPI api) { view.detachJSAPI(api); }
    public void setJSAPIInjectionFilter(java.util.function.Predicate<net.gamatron.ujr.api.dom.DomJSAPIInjectionRequest> filter) { view.setJSAPIInjectionFilter(filter); }
    public net.gamatron.ujr.api.dom.DomTriggers createDOMTriggers() { return view.createDOMTriggers(); }
    public net.gamatron.ujr.api.dom.DomDataTypeBuilder createDOMDataTypeBuilder(String name) { return view.createDOMDataTypeBuilder(name); }
    public net.gamatron.ujr.api.dom.DomDataContext createDOMDataContext() { return view.createDOMDataContext(); }
    public net.gamatron.ujr.api.dom.DomDataContext createDOMDataContextThreadSafe() { return view.createDOMDataContextThreadSafe(); }
    public boolean attachDOMDataContext(net.gamatron.ujr.api.dom.DomDataContext context, int flags, String... origins) { return view.attachDOMDataContext(context, flags, origins); }
    public void detachDOMDataContext(net.gamatron.ujr.api.dom.DomDataContext context) { view.detachDOMDataContext(context); }
    /** Origin rules follow the SDK syntax. Empty rules use the SDK's app-content defaults. */
    public boolean attachDOMTriggers(net.gamatron.ujr.api.dom.DomTriggers triggers, int flags, String... origins) { return view.attachDOMTriggers(triggers, flags, origins); }
    public void detachDOMTriggers(net.gamatron.ujr.api.dom.DomTriggers triggers) { view.detachDOMTriggers(triggers); }
    public void setDOMTriggersInjectionFilter(java.util.function.Predicate<net.gamatron.ujr.api.dom.DomTriggersInjectionRequest> filter) { view.setDOMTriggersInjectionFilter(filter); }
    private final UlView view;

    // Do not use this constructor, it's only for internal use by platforms!

    /**
     * Creates an Ultralight view from a platform abstraction.
     * <p>
     * If you are consuming the library, use {@link UltralightRenderer#createView(int, int, UlViewConfig)} instead!
     *
     * @param view the platform abstraction
     */
    public UltralightView(UlView view) {
        this.view = view;
    }

    /**
     * Retrieves the URL of the current page loaded into this View.
     *
     * @return the url of the current page loaded into this View, if any
     */
    public String url() {
        return view.url();
    }

    /**
     * Retrieves the title of the current page loaded into this View.
     *
     * @return the title of the current page loaded into this View, if any
     */
    public String title() {
        return view.title();
    }

    /**
     * Retrieves the width of this View.
     *
     * @return the width of this View in pixels
     */
    public long width() {
        return view.width();
    }

    /**
     * Retrieves the height of this View.
     *
     * @return the height of this View in pixels
     */
    public long height() {
        return view.height();
    }

    /**
     * Retrieves  the device scale, ie. the amount to scale page units to screen pixels.
     * <p>
     * For example, a value of 1.0 is equivalent to 100% zoom. A value of 2.0 is 200% zoom.
     *
     * @return the device scale of this View
     */
    public double deviceScale() {
        return view.deviceScale();
    }

    /**
     * Sets the device scale.
     *
     * @param scale the new device scale
     */
    public void setDeviceScale(double scale) {
        view.setDeviceScale(scale);
    }

    /**
     * Determines whether the View is GPU-accelerated. If this is false, the page will be rendered
     * via the CPU renderer.
     *
     * @return true if the View is GPU-accelerated, false otherwise
     */
    public boolean isAccelerated() {
        return view.isAccelerated();
    }

    /**
     * Determines whether the View supports transparent backgrounds.
     *
     * @return true if the View supports transparent backgrounds, false otherwise
     */
    public boolean isTransparent() {
        return view.isTransparent();
    }

    /**
     * Determines whether the main frame of the View is currently loading.
     *
     * @return true if the main frame of the View is currently loading, false otherwise
     */
    public boolean isLoading() {
        return view.isLoading();
    }

    // TODO: renderTarget

    /**
     * Retrieves the {@link UltralightSurface} for the View (native pixel buffer that the CPU renderer draws into).
     *
     * @return the {@link UltralightSurface} for the View, or null if the View is GPU-accelerated
     */
    public UltralightSurface surface() {
        return view.surface();
    }

    /**
     * Load a raw string of HTML, the View will navigate to it as a new page.
     *
     * @param html the raw HTML string to load
     */
    public void loadHTML(String html) {
        loadHTML(html, "");
    }

    /**
     * Load a raw string of HTML, the View will navigate to it as a new page.
     *
     * @param html the raw HTML string to load
     * @param url  an optional URL for this load (to make it appear as if we loaded this HTML
     *             from a certain URL). Can be used for resolving relative URLs and cross-origin
     *             rules.
     */
    public void loadHTML(String html, String url) {
        loadHTML(html, url, false);
    }

    /**
     * Load a raw string of HTML, the View will navigate to it as a new page.
     *
     * @param html         the raw HTML string to load
     * @param url          an optional URL for this load (to make it appear as if we loaded this HTML
     *                     from a certain URL). Can be used for resolving relative URLs and cross-origin
     *                     rules.
     * @param addToHistory whether this load should be added to the session's history
     *                     (eg, the back/forward list).
     */
    public void loadHTML(String html, String url, boolean addToHistory) {
        view.loadHTML(html, url, addToHistory);
    }

    /**
     * Load a URL, the View will navigate to it as a new page.
     * <p>
     * You can use File URLs (eg, file:///page.html) but you must define your own FileSystem
     * implementation. {@link UltralightPlatform#setFilesystem(UltralightFilesystem)}
     *
     * @param url the URL to load
     */
    public void loadURL(String url) {
        view.loadURL(url);
    }

    /**
     * Resize View to a certain size.
     *
     * @param width  the new width, in pixels
     * @param height the new height, in pixel.
     */
    public void resize(long width, long height) {
        view.resize(width, height);
    }

    /** @return a snapshot of the accelerated view's render target */
    public net.gamatron.ujr.api.gpu.UltralightRenderTarget renderTarget() { return view.renderTarget(); }

    /**
     * Locks and returns the page's main JavaScript context.
     * <p>
     * The returned context owns the native view lock and must be closed on the same thread before
     * another thread can modify JavaScript state. The context becomes invalid after it is closed.
     * Prefer try-with-resources:
     * <pre>{@code
     * try (JSGlobalContext context = view.lockJSContext()) {
     *     // Access window, document, and other JavaScript objects through context.
     * }
     * }</pre>
     *
     * @return the locked page context
     */
    public JSGlobalContext lockJSContext() {
        return new JSGlobalContext(view.lockJSContext());
    }

    // Skipped javascriptVM

    // TODO: fix doc comment references

    /**
     * Helper function to evaluate a raw string of JavaScript and return the result as a String.
     * <p>
     * If you need lower-level access to native JavaScript values, you should get a reference to
     * the JS context and call
     * {@link net.gamatron.ujr.api.javascript.JSContext#evaluateScript(String, JSObject, String, int)}
     * in the JavaScriptCore API.
     *
     * @param script a string of Javascript to evaluate in the main frame
     * @return the javascript result typecast to a String
     * @throws JavaScriptException if an exception occurred while evaluating the script
     */
    public String evaluateScript(String script) throws JavaScriptException {
        return view.evaluateScript(script);
    }

    /**
     * Determines whether we can navigate backwards in history.
     *
     * @return true if we can navigate backwards in history, false otherwise
     */
    public boolean canGoBack() {
        return view.canGoBack();
    }

    /**
     * Determines whether we can navigate forwards in history.
     *
     * @return true if we can navigate forwards in history, false otherwise
     */
    public boolean canGoForward() {
        return view.canGoForward();
    }

    /**
     * Navigate backwards in history.
     */
    public void goBack() {
        view.goBack();
    }

    /**
     * Navigate forwards in history.
     */
    public void goForward() {
        view.goForward();
    }

    /**
     * Navigate to an arbitrary offset in history.
     *
     * @param offset the offset to navigate to, where a negative value indicates a backwards offset
     */
    public void goToHistoryOffset(int offset) {
        view.goToHistoryOffset(offset);
    }

    /**
     * Reload current page.
     */
    public void reload() {
        view.reload();
    }

    /**
     * Stop all page loads.
     */
    public void stop() {
        view.stop();
    }

    /**
     * Give focus to the View.
     * <p>
     * You should call this to give visual indication that the View has input focus (changes active
     * text selection colors, for example).
     */
    public void focus() {
        view.focus();
    }

    /**
     * Remove focus from the View and unfocus any focused input elements.
     * <p>
     * You should call this to give visual indication that the View has lost input focus.
     */
    public void unfocus() {
        view.unfocus();
    }

    /**
     * Determines whether the View has focus.
     *
     * @return true if the View has focus, false otherwise
     */
    public boolean hasFocus() {
        return view.hasFocus();
    }

    /**
     * Determines whether the View has an input element with visible keyboard focus (indicated by a
     * blinking caret).
     * <p>
     * You can use this to decide whether the View should consume keyboard input events
     * (useful in games with mixed UI and key handling).
     *
     * @return true if the View has an input element with keyboard focus, false otherwise
     */
    public boolean hasInputFocus() {
        return view.hasInputFocus();
    }

    /**
     * Fires a keyboard event.
     * <p>
     * Only events of the {@link net.gamatron.ujr.api.event.UlKeyEventType#CHAR} type actually generate
     * text in input fields.
     *
     * @param event the event to fire
     */
    public void fireKeyEvent(UlKeyEvent event) {
        view.fireKeyEvent(event);
    }

    /**
     * Fire a mouse event.
     *
     * @param event the event to fire
     */
    public void fireMouseEvent(UlMouseEvent event) {
        view.fireMouseEvent(event);
    }

    /**
     * Fire a scroll event.
     *
     * @param event the event to fire
     */
    public void fireScrollEvent(UlScrollEvent event) {
        view.fireScrollEvent(event);
    }

    /**
     * Set a ViewListener to receive callbacks for View-related events.
     *
     * @param listener the listener to set
     */
    public void setViewListener(UltralightViewListener listener) {
        view.setViewListener(listener);
    }

    /**
     * Retrieves the active view listener.
     *
     * @return the active view listener, or null if none is set
     */
    public UltralightViewListener viewListener() {
        return view.viewListener();
    }

    /**
     * Set a LoadListener to receive callbacks for Load-related events.
     *
     * @param listener the listener to set
     */
    public void setLoadListener(UltralightLoadListener listener) {
        view.setLoadListener(listener);
    }

    /**
     * Retrieves the active load listener.
     *
     * @return the active load listener, or null if none is set
     */
    public UltralightLoadListener loadListener() {
        return view.loadListener();
    }

    /**
     * Set whether this View should be repainted during the next call to {@link UltralightRenderer#render()}.
     * <p>
     * This flag is automatically set whenever the page content changes but you can set it
     * directly in case you need to force a repaint.
     *
     * @param needsPaint true if this View should be repainted during the next call to {@link UltralightRenderer#render()},
     *                   false otherwise
     */
    public void setNeedsPaint(boolean needsPaint) {
        view.setNeedsPaint(needsPaint);
    }

    /**
     * Determines whether this View should be repainted during the next call to
     * {@link UltralightRenderer#render()}.
     *
     * @return true if this View should be repainted during the next call to {@link UltralightRenderer#render()},
     * false otherwise
     */
    public boolean needsPaint() {
        return view.needsPaint();
    }

    // TODO: fix doc comment references

    /**
     * Create an Inspector View to inspect / debug this View locally.
     * <p>
     * This will only succeed if you have the inspector assets in your filesystem - the inspector
     * will look for {@code file:///inspector/Main.html} when it first loads.
     * <p>
     * You must handle ViewListener::OnCreateInspectorView so that the library has a View to display
     * the inspector in. This function will call this event only if an inspector view is not
     * currently active.
     */
    public void createLocalInspectorView() {
        view.createLocalInspectorView();
    }

    // Only for use by platform implementations
    public UlView getImplementation() {
        return view;
    }

    @Override
    public void close() {
        view.close();
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof UltralightView)) {
            return false;
        }

        return view.equals(((UltralightView) obj).view);
    }

    @Override
    public int hashCode() {
        return view.hashCode();
    }
    // BEGIN GENERATED SDK 2 ACCESSORS
    /** SDK 2 binding for {@code View::editor()->Execute}. */
    public boolean executeEditingCommand(net.gamatron.ujr.api.config.UlEditorCommand command) { return view.executeEditingCommand(command); }
    /** SDK 2 binding for {@code View::editor()->CanExecute}. */
    public boolean canExecuteEditingCommand(net.gamatron.ujr.api.config.UlEditorCommand command) { return view.canExecuteEditingCommand(command); }
    /** SDK 2 binding for {@code View::editor()->InsertText}. */
    public boolean insertText(String text) { return view.insertText(text); }
    /** SDK 2 binding for {@code View::editor()->CommitComposition}. */
    public boolean commitComposition(String text) { return view.commitComposition(text); }
    /** SDK 2 binding for {@code View::editor()->FinishComposition}. */
    public boolean finishComposition() { return view.finishComposition(); }
    /** SDK 2 binding for {@code View::editor()->CancelComposition}. */
    public boolean cancelComposition() { return view.cancelComposition(); }
    /** SDK 2 binding for {@code View::editor()->HasComposition}. */
    public boolean hasComposition() { return view.hasComposition(); }
    /** SDK 2 binding for {@code View::editor()->GetCompositionCharacterCount}. */
    public long compositionCharacterCount() { return view.compositionCharacterCount(); }
    /** SDK 2 binding for {@code View::editor()->GetTextInRange}. */
    public String textInRange(long start, long end) { return view.textInRange(start, end); }
    /** SDK 2 binding for {@code View::editor()->ReplaceTextInRange}. */
    public boolean replaceTextInRange(long start, long end, String text) { return view.replaceTextInRange(start, end, text); }
    /** SDK 2 binding for {@code View::display_id}. */
    public long displayId() { return view.displayId(); }
    /** SDK 2 binding for {@code View::set_display_id}. */
    public void setDisplayId(long id) { view.setDisplayId(id); }
    /** SDK 2 binding for {@code View::is_settled}. */
    public boolean isSettled() { return view.isSettled(); }
    /** SDK 2 binding for {@code View::Resize}. */
    public void resize(long width, long height, double scale) { view.resize(width, height, scale); }
    /** SDK 2 binding for {@code View::set_visible}. */
    public void setVisible(boolean visible) { view.setVisible(visible); }
    /** SDK 2 binding for {@code View::is_visible}. */
    public boolean isVisible() { return view.isVisible(); }
    /** SDK 2 binding for {@code View::set_max_render_fps}. */
    public void setMaxRenderFps(long fps) { view.setMaxRenderFps(fps); }
    /** SDK 2 binding for {@code View::max_render_fps}. */
    public long maxRenderFps() { return view.maxRenderFps(); }
    /** SDK 2 binding for {@code View::set_preferred_color_scheme}. */
    public void setPreferredColorScheme(net.gamatron.ujr.api.config.UlColorScheme scheme) { view.setPreferredColorScheme(scheme); }
    /** SDK 2 binding for {@code View::preferred_color_scheme}. */
    public net.gamatron.ujr.api.config.UlColorScheme preferredColorScheme() { return view.preferredColorScheme(); }
    /** SDK 2 binding for {@code View::set_compositor_debug_info_enabled}. */
    public void setCompositorDebugInfoEnabled(boolean enabled) { view.setCompositorDebugInfoEnabled(enabled); }
    /** SDK 2 binding for {@code View::compositor_debug_info_enabled}. */
    public boolean compositorDebugInfoEnabled() { return view.compositorDebugInfoEnabled(); }
    /** SDK 2 binding for {@code View::RenderTreeAsString}. */
    public String renderTreeAsString(int flags) { return view.renderTreeAsString(flags); }
    /** SDK 2 binding for {@code View::PageSource}. */
    public String pageSource() { return view.pageSource(); }
    /** SDK 2 binding for {@code View::DumpAsText}. */
    public String dumpAsText(boolean childFrames) { return view.dumpAsText(childFrames); }
    /** SDK 2 binding for {@code View::CancelDownload}. */
    public void cancelDownload(long id) { view.cancelDownload(id); }
    /** SDK 2 binding for {@code View::damage_verify_mismatches}. */
    public long damageVerifyMismatches() { return view.damageVerifyMismatches(); }
    // END GENERATED SDK 2 ACCESSORS
}
