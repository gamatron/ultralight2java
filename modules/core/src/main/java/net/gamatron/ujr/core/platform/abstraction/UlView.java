package net.gamatron.ujr.core.platform.abstraction;

import net.gamatron.ujr.api.event.UlKeyEvent;
import net.gamatron.ujr.api.event.UlMouseEvent;
import net.gamatron.ujr.api.event.UlScrollEvent;
import net.gamatron.ujr.api.javascript.JavaScriptException;
import net.gamatron.ujr.api.listener.UltralightLoadListener;
import net.gamatron.ujr.api.listener.UltralightViewListener;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSGlobalContext;
import net.gamatron.ujr.api.surface.UltralightSurface;

public interface UlView extends AutoCloseable {
    default net.gamatron.ujr.api.dom.DomDocument domDocument() { throw new UnsupportedOperationException("DOM is unsupported by this platform"); }
    default net.gamatron.ujr.api.dom.DomJSContext jsContext() { throw new UnsupportedOperationException("SDK page scripting is unsupported by this platform"); }
    default boolean setComposition(String text, net.gamatron.ujr.api.editor.CompositionSegment[] segments, net.gamatron.ujr.api.editor.CompositionRange selection) { throw new UnsupportedOperationException("Editor composition unsupported"); }
    default net.gamatron.ujr.api.math.FloatRect caretBounds() { throw new UnsupportedOperationException("Editor geometry unsupported"); }
    default net.gamatron.ujr.api.math.FloatRect compositionBounds() { throw new UnsupportedOperationException("Editor geometry unsupported"); }
    default net.gamatron.ujr.api.math.FloatRect compositionCharacterBounds(long index) { throw new UnsupportedOperationException("Editor geometry unsupported"); }
    default net.gamatron.ujr.api.editor.CompositionRange selectionOffsets() { throw new UnsupportedOperationException("Editor offsets unsupported"); }
    default net.gamatron.ujr.api.editor.CompositionRange compositionOffsets() { throw new UnsupportedOperationException("Editor offsets unsupported"); }
    default void setEditorListener(net.gamatron.ujr.api.listener.UltralightEditorListener listener) { throw new UnsupportedOperationException("Editor listener unsupported"); }
    default net.gamatron.ujr.api.listener.UltralightEditorListener editorListener() { throw new UnsupportedOperationException("Editor listener unsupported"); }
    default void setDownloadListener(net.gamatron.ujr.api.listener.UltralightDownloadListener listener) { throw new UnsupportedOperationException("Download listener unsupported"); }
    default net.gamatron.ujr.api.listener.UltralightDownloadListener downloadListener() { throw new UnsupportedOperationException("Download listener unsupported"); }
    default void setNetworkListener(net.gamatron.ujr.api.listener.UltralightNetworkListener listener) { throw new UnsupportedOperationException("Network listener unsupported"); }
    default net.gamatron.ujr.api.listener.UltralightNetworkListener networkListener() { throw new UnsupportedOperationException("Network listener unsupported"); }
    default net.gamatron.ujr.api.dom.DomJSAPI createJSAPI(String rootPath) { throw new UnsupportedOperationException("JSAPI unsupported"); }
    default net.gamatron.ujr.api.dom.DomJSClass createJSClass(String name) { throw new UnsupportedOperationException("JSClass unsupported"); }
    default boolean attachJSAPI(net.gamatron.ujr.api.dom.DomJSAPI api, int flags, String[] origins) { throw new UnsupportedOperationException("JSAPI unsupported"); }
    default void detachJSAPI(net.gamatron.ujr.api.dom.DomJSAPI api) { throw new UnsupportedOperationException("JSAPI unsupported"); }
    default void setJSAPIInjectionFilter(java.util.function.Predicate<net.gamatron.ujr.api.dom.DomJSAPIInjectionRequest> filter) { throw new UnsupportedOperationException("JSAPI unsupported"); }
    default net.gamatron.ujr.api.dom.DomTriggers createDOMTriggers() { throw new UnsupportedOperationException("DOM is unsupported by this platform"); }
    default net.gamatron.ujr.api.dom.DomDataTypeBuilder createDOMDataTypeBuilder(String name) { throw new UnsupportedOperationException("DOM data is unsupported by this platform"); }
    default net.gamatron.ujr.api.dom.DomDataContext createDOMDataContext() { throw new UnsupportedOperationException("DOM data is unsupported by this platform"); }
    default net.gamatron.ujr.api.dom.DomDataContext createDOMDataContextThreadSafe() { throw new UnsupportedOperationException("DOM data is unsupported by this platform"); }
    default boolean attachDOMDataContext(net.gamatron.ujr.api.dom.DomDataContext context, int flags, String[] origins) { throw new UnsupportedOperationException("DOM data is unsupported by this platform"); }
    default void detachDOMDataContext(net.gamatron.ujr.api.dom.DomDataContext context) { throw new UnsupportedOperationException("DOM data is unsupported by this platform"); }
    default boolean attachDOMTriggers(net.gamatron.ujr.api.dom.DomTriggers triggers, int flags, String[] origins) { throw new UnsupportedOperationException("DOM is unsupported by this platform"); }
    default void detachDOMTriggers(net.gamatron.ujr.api.dom.DomTriggers triggers) { throw new UnsupportedOperationException("DOM is unsupported by this platform"); }
    default void setDOMTriggersInjectionFilter(java.util.function.Predicate<net.gamatron.ujr.api.dom.DomTriggersInjectionRequest> filter) { throw new UnsupportedOperationException("DOM is unsupported by this platform"); }
    String url();

    @Override
    void close();

    String title();

    long width();

    long height();

    double deviceScale();

    void setDeviceScale(double scale);

    boolean isAccelerated();

    boolean isTransparent();

    boolean isLoading();

    default net.gamatron.ujr.api.gpu.UltralightRenderTarget renderTarget() { throw new UnsupportedOperationException("Render target not supported"); }

    UltralightSurface surface();

    void loadHTML(String html, String url, boolean addToHistory);

    void loadURL(String url);

    void resize(long width, long height);

    JSCJSGlobalContext lockJSContext();

    // Skipped: JavaScriptVM

    String evaluateScript(String script) throws JavaScriptException;

    boolean canGoBack();

    boolean canGoForward();

    void goBack();

    void goForward();

    void goToHistoryOffset(int offset);

    void reload();

    void stop();

    void focus();

    void unfocus();

    boolean hasFocus();

    boolean hasInputFocus();

    void fireKeyEvent(UlKeyEvent event);

    void fireMouseEvent(UlMouseEvent event);

    void fireScrollEvent(UlScrollEvent event);

    void setViewListener(UltralightViewListener listener);

    UltralightViewListener viewListener();

    void setLoadListener(UltralightLoadListener listener);

    UltralightLoadListener loadListener();

    void setNeedsPaint(boolean needsPaint);

    boolean needsPaint();

    void createLocalInspectorView();
    // BEGIN GENERATED SDK 2 ACCESSORS
    /** SDK 2 binding for {@code View::editor()->Execute}. */
    default boolean executeEditingCommand(net.gamatron.ujr.api.config.UlEditorCommand command) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::editor()->CanExecute}. */
    default boolean canExecuteEditingCommand(net.gamatron.ujr.api.config.UlEditorCommand command) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::editor()->InsertText}. */
    default boolean insertText(String text) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::editor()->CommitComposition}. */
    default boolean commitComposition(String text) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::editor()->FinishComposition}. */
    default boolean finishComposition() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::editor()->CancelComposition}. */
    default boolean cancelComposition() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::editor()->HasComposition}. */
    default boolean hasComposition() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::editor()->GetCompositionCharacterCount}. */
    default long compositionCharacterCount() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::editor()->GetTextInRange}. */
    default String textInRange(long start, long end) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::editor()->ReplaceTextInRange}. */
    default boolean replaceTextInRange(long start, long end, String text) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::display_id}. */
    default long displayId() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::set_display_id}. */
    default void setDisplayId(long id) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::is_settled}. */
    default boolean isSettled() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::Resize}. */
    default void resize(long width, long height, double scale) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::set_visible}. */
    default void setVisible(boolean visible) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::is_visible}. */
    default boolean isVisible() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::set_max_render_fps}. */
    default void setMaxRenderFps(long fps) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::max_render_fps}. */
    default long maxRenderFps() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::set_preferred_color_scheme}. */
    default void setPreferredColorScheme(net.gamatron.ujr.api.config.UlColorScheme scheme) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::preferred_color_scheme}. */
    default net.gamatron.ujr.api.config.UlColorScheme preferredColorScheme() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::set_compositor_debug_info_enabled}. */
    default void setCompositorDebugInfoEnabled(boolean enabled) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::compositor_debug_info_enabled}. */
    default boolean compositorDebugInfoEnabled() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::RenderTreeAsString}. */
    default String renderTreeAsString(int flags) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::PageSource}. */
    default String pageSource() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::DumpAsText}. */
    default String dumpAsText(boolean childFrames) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::CancelDownload}. */
    default void cancelDownload(long id) { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    /** SDK 2 binding for {@code View::damage_verify_mismatches}. */
    default long damageVerifyMismatches() { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }
    // END GENERATED SDK 2 ACCESSORS
}
