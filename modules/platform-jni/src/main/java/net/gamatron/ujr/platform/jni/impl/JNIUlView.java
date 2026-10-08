package net.gamatron.ujr.platform.jni.impl;

import net.gamatron.ujr.api.bitmap.UltralightBitmapSurface;
import net.gamatron.ujr.api.event.UlKeyEvent;
import net.gamatron.ujr.api.event.UlMouseEvent;
import net.gamatron.ujr.api.event.UlScrollEvent;
import net.gamatron.ujr.api.javascript.JavaScriptException;
import net.gamatron.ujr.api.listener.UltralightLoadListener;
import net.gamatron.ujr.api.listener.UltralightViewListener;
import net.gamatron.ujr.api.surface.UltralightSurface;
import net.gamatron.ujr.core.platform.abstraction.UlBitmapSurface;
import net.gamatron.ujr.core.platform.abstraction.UlView;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSGlobalContext;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.gc.NativeResource;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;
import net.gamatron.ujr.platform.jni.gc.RendererChildResource;
import net.gamatron.ujr.core.UltralightJava;
import net.gamatron.ujr.platform.jni.wrapper.listener.JNIUlLoadListener;
import net.gamatron.ujr.platform.jni.wrapper.listener.JNIUlViewListener;
import net.gamatron.ujr.platform.jni.wrapper.surface.JNIUlSurface;

import java.util.Objects;

public class JNIUlView implements UlView, RendererChildResource {
    @Override public net.gamatron.ujr.api.dom.DomDataTypeBuilder createDOMDataTypeBuilder(String name) {
        validateNativeResource();
        return net.gamatron.ujr.platform.jni.dom.JNIDomDataTypeBuilder.wrap(nativeCreateDOMDataTypeBuilder(Objects.requireNonNull(name)));
    }
    private native long nativeCreateDOMDataTypeBuilder(String name);
    @Override public net.gamatron.ujr.api.dom.DomDataContext createDOMDataContext() {
        validateNativeResource(); return net.gamatron.ujr.platform.jni.dom.JNIDomDataContext.wrap(nativeCreateDOMDataContext());
    }
    private native long nativeCreateDOMDataContext();
    @Override public net.gamatron.ujr.api.dom.DomDataContext createDOMDataContextThreadSafe() {
        validateNativeResource(); return net.gamatron.ujr.platform.jni.dom.JNIDomDataContext.wrapThreadSafe(nativeCreateDOMDataContextThreadSafe());
    }
    private native long nativeCreateDOMDataContextThreadSafe();
    @Override public boolean attachDOMDataContext(net.gamatron.ujr.api.dom.DomDataContext context, int flags, String[] origins) {
        validateNativeResource();
        var nativeContext = (net.gamatron.ujr.platform.jni.dom.JNIDomDataContext) Objects.requireNonNull(context);
        Objects.requireNonNull(origins);
        try { synchronized(nativeContext.lockForView()) {
            boolean added = nativeContext.trackViewAttachment(this);
            boolean attached = nativeAttachDOMDataContext(nativeContext.handleForView(), flags, origins, nativeContext.attachmentForView(this));
            if (!attached && added) nativeContext.trackViewDetachment(this);
            return attached;
        } }
        finally { java.lang.ref.Reference.reachabilityFence(context); }
    }
    private native boolean nativeAttachDOMDataContext(long context, int flags, String[] origins, Object attachment);
    @Override public void detachDOMDataContext(net.gamatron.ujr.api.dom.DomDataContext context) {
        validateNativeResource();
        var nativeContext = (net.gamatron.ujr.platform.jni.dom.JNIDomDataContext) Objects.requireNonNull(context);
        try { synchronized(nativeContext.lockForView()) { nativeDetachDOMDataContext(nativeContext.handleForView(), nativeContext.attachmentForView(this)); nativeContext.trackViewDetachment(this); } }
        finally { java.lang.ref.Reference.reachabilityFence(context); }
    }
    private native void nativeDetachDOMDataContext(long context, Object attachment);
    @Override public net.gamatron.ujr.api.dom.DomDocument domDocument() {
        validateNativeResource();
        return net.gamatron.ujr.platform.jni.dom.JNIDomDocument.wrap(nativeDOMDocument());
    }
    private native long nativeDOMDocument();
    @Override public net.gamatron.ujr.api.dom.DomJSContext jsContext() {
        validateNativeResource();
        return net.gamatron.ujr.platform.jni.dom.JNIDomJSContext.wrap(nativeJSContext());
    }
    private native long nativeJSContext();
    @Override public boolean setComposition(String text, net.gamatron.ujr.api.editor.CompositionSegment[] segments, net.gamatron.ujr.api.editor.CompositionRange selection) {
        validateNativeResource(); Objects.requireNonNull(text); Objects.requireNonNull(selection);
        var snapshot = segments == null ? null : segments.clone();
        if (snapshot != null) for (var segment : snapshot) Objects.requireNonNull(segment);
        return nativeSetComposition(text, snapshot, selection.start(), selection.end());
    }
    private native boolean nativeSetComposition(String text, net.gamatron.ujr.api.editor.CompositionSegment[] segments, long start, long end);
    @Override public net.gamatron.ujr.api.math.FloatRect caretBounds() { validateNativeResource(); return nativeEditorBounds(0, 0); }
    @Override public net.gamatron.ujr.api.math.FloatRect compositionBounds() { validateNativeResource(); return nativeEditorBounds(1, 0); }
    @Override public net.gamatron.ujr.api.math.FloatRect compositionCharacterBounds(long index) {
        validateNativeResource(); if (index < 0 || index > 0xFFFF_FFFFL) throw new IllegalArgumentException("Invalid composition character index");
        return nativeEditorBounds(2, index);
    }
    private native net.gamatron.ujr.api.math.FloatRect nativeEditorBounds(int kind, long index);
    @Override public net.gamatron.ujr.api.editor.CompositionRange selectionOffsets() { validateNativeResource(); return nativeEditorOffsets(false); }
    @Override public net.gamatron.ujr.api.editor.CompositionRange compositionOffsets() { validateNativeResource(); return nativeEditorOffsets(true); }
    private native net.gamatron.ujr.api.editor.CompositionRange nativeEditorOffsets(boolean composition);
    private net.gamatron.ujr.api.listener.UltralightEditorListener editorListenerDelegate;
    private net.gamatron.ujr.api.listener.UltralightDownloadListener downloadListenerDelegate;
    private net.gamatron.ujr.api.listener.UltralightNetworkListener networkListenerDelegate;
    @Override public void setDownloadListener(net.gamatron.ujr.api.listener.UltralightDownloadListener listener) {
        validateNativeResource();
        nativeSetDownloadListener(listener == null ? null : new net.gamatron.ujr.platform.jni.wrapper.listener.JNIUlDownloadListener(this, listener)); downloadListenerDelegate = listener;
    }
    private native void nativeSetDownloadListener(net.gamatron.ujr.platform.jni.wrapper.listener.JNIUlDownloadListener listener);
    @Override public net.gamatron.ujr.api.listener.UltralightDownloadListener downloadListener() { validateNativeResource(); return downloadListenerDelegate; }
    @Override public void setNetworkListener(net.gamatron.ujr.api.listener.UltralightNetworkListener listener) {
        validateNativeResource();
        nativeSetNetworkListener(listener == null ? null : new net.gamatron.ujr.platform.jni.wrapper.listener.JNIUlNetworkListener(this, listener)); networkListenerDelegate = listener;
    }
    private native void nativeSetNetworkListener(net.gamatron.ujr.platform.jni.wrapper.listener.JNIUlNetworkListener listener);
    @Override public net.gamatron.ujr.api.listener.UltralightNetworkListener networkListener() { validateNativeResource(); return networkListenerDelegate; }
    @Override public void setEditorListener(net.gamatron.ujr.api.listener.UltralightEditorListener listener) {
        validateNativeResource();
        nativeSetEditorListener(listener == null ? null : new net.gamatron.ujr.platform.jni.wrapper.listener.JNIUlEditorListener(this, listener));
        editorListenerDelegate = listener;
    }
    private native void nativeSetEditorListener(net.gamatron.ujr.platform.jni.wrapper.listener.JNIUlEditorListener listener);
    @Override public net.gamatron.ujr.api.listener.UltralightEditorListener editorListener() { validateNativeResource(); return editorListenerDelegate; }
    @Override public net.gamatron.ujr.api.dom.DomTriggers createDOMTriggers() {
        validateNativeResource();
        return net.gamatron.ujr.platform.jni.dom.JNIDomTriggers.wrap(nativeCreateDOMTriggers());
    }
    private native long nativeCreateDOMTriggers();
    @Override public boolean attachDOMTriggers(net.gamatron.ujr.api.dom.DomTriggers triggers, int flags, String[] origins) {
        validateNativeResource();
        var nativeTriggers = (net.gamatron.ujr.platform.jni.dom.JNIDomTriggers) Objects.requireNonNull(triggers);
        try { return nativeAttachDOMTriggers(nativeTriggers.handleForView(), flags, Objects.requireNonNull(origins)); }
        finally { java.lang.ref.Reference.reachabilityFence(triggers); }
    }
    private native boolean nativeAttachDOMTriggers(long triggers, int flags, String[] origins);
    @Override public void detachDOMTriggers(net.gamatron.ujr.api.dom.DomTriggers triggers) {
        validateNativeResource();
        var nativeTriggers = (net.gamatron.ujr.platform.jni.dom.JNIDomTriggers) Objects.requireNonNull(triggers);
        try { nativeDetachDOMTriggers(nativeTriggers.handleForView()); }
        finally { java.lang.ref.Reference.reachabilityFence(triggers); }
    }
    private native void nativeDetachDOMTriggers(long triggers);
    @Override public void setDOMTriggersInjectionFilter(java.util.function.Predicate<net.gamatron.ujr.api.dom.DomTriggersInjectionRequest> filter) {
        validateNativeResource(); nativeSetDOMTriggersInjectionFilter(filter);
    }
    private native void nativeSetDOMTriggersInjectionFilter(java.util.function.Predicate<net.gamatron.ujr.api.dom.DomTriggersInjectionRequest> filter);
    @NativeAccess
    private long handle;
    @NativeAccess private long identity;

    @NativeAccess
    private long nativeCollector;
    private UltralightViewListener viewListenerDelegate;
    private UltralightLoadListener loadListenerDelegate;
    @Override public net.gamatron.ujr.api.dom.DomJSAPI createJSAPI(String rootPath) {
        validateNativeResource(); return net.gamatron.ujr.platform.jni.dom.JNIDomJSAPI.wrap(nativeCreateJSAPI(rootPath));
    }
    private native long nativeCreateJSAPI(String rootPath);
    @Override public net.gamatron.ujr.api.dom.DomJSClass createJSClass(String name) {
        validateNativeResource();
        return net.gamatron.ujr.platform.jni.dom.JNIDomJSClass.wrap(nativeCreateJSClass(name));
    }
    private native long nativeCreateJSClass(String name);
    @Override public boolean attachJSAPI(net.gamatron.ujr.api.dom.DomJSAPI api, int flags, String[] origins) {
        validateNativeResource(); var nativeApi = (net.gamatron.ujr.platform.jni.dom.JNIDomJSAPI) Objects.requireNonNull(api);
        try { return nativeAttachJSAPI(nativeApi.handleForView(), flags, Objects.requireNonNull(origins)); }
        finally { java.lang.ref.Reference.reachabilityFence(api); }
    }
    private native boolean nativeAttachJSAPI(long api, int flags, String[] origins);
    @Override public void detachJSAPI(net.gamatron.ujr.api.dom.DomJSAPI api) {
        validateNativeResource(); var nativeApi = (net.gamatron.ujr.platform.jni.dom.JNIDomJSAPI) Objects.requireNonNull(api);
        try { nativeDetachJSAPI(nativeApi.handleForView()); }
        finally { java.lang.ref.Reference.reachabilityFence(api); }
    }
    private native void nativeDetachJSAPI(long api);
    private java.util.function.Predicate<net.gamatron.ujr.api.dom.DomJSAPIInjectionRequest> jsapiInjectionFilter;
    @Override public void setJSAPIInjectionFilter(java.util.function.Predicate<net.gamatron.ujr.api.dom.DomJSAPIInjectionRequest> filter) {
        validateNativeResource();
        nativeSetJSAPIInjectionFilter(filter == null ? null : new net.gamatron.ujr.platform.jni.dom.JNIDomJSInjectionFilter(this, filter));
        jsapiInjectionFilter = filter;
    }
    private native void nativeSetJSAPIInjectionFilter(net.gamatron.ujr.platform.jni.dom.JNIDomJSInjectionFilter filter);

    private JNIUlView() {
        throw new RuntimeException("Allocate in native code without calling constructor");
    }

    @Override
    public void close() {
        if (nativeCollector == 0) return;
        UltralightJava.getActiveInstance().validateThread();
        ObjectCollector.dispose(this, nativeCollector);
    }

    @Override
    public void invalidateNativeResource() {
        handle = 0;
        nativeCollector = 0;
        viewListenerDelegate = null;
        loadListenerDelegate = null;
        editorListenerDelegate = null;
        downloadListenerDelegate = null;
        networkListenerDelegate = null;
        jsapiInjectionFilter = null;
    }

    @Override
    public boolean isNativeResourceClosed() {
        return nativeCollector == 0;
    }

    @Override public long nativeCollectorHandle() { return nativeCollector; }

    @Override
    public net.gamatron.ujr.api.gpu.UltralightRenderTarget renderTarget() {
        validateNativeResource();
        return new net.gamatron.ujr.api.gpu.UltralightRenderTarget(nativeRenderTarget());
    }
    private native byte[] nativeRenderTarget();

    @Override
    public String url() {
        validateNativeResource();
        return nativeUrl();
    }

    private native String nativeUrl();

    @Override
    public String title() {
        validateNativeResource();
        return nativeTitle();
    }

    private native String nativeTitle();

    @Override
    public long width() {
        validateNativeResource();
        return nativeWidth();
    }

    private native long nativeWidth();

    @Override
    public long height() {
        validateNativeResource();
        return nativeHeight();
    }

    private native long nativeHeight();

    @Override
    public double deviceScale() {
        validateNativeResource();
        return nativeDeviceScale();
    }

    private native double nativeDeviceScale();

    @Override
    public void setDeviceScale(double scale) {
        validateNativeResource();
        nativeSetDeviceScale(scale);
    }

    private native void nativeSetDeviceScale(double scale);

    @Override
    public boolean isAccelerated() {
        validateNativeResource();
        return nativeIsAccelerated();
    }

    private native boolean nativeIsAccelerated();

    @Override
    public boolean isTransparent() {
        validateNativeResource();
        return nativeIsTransparent();
    }

    private native boolean nativeIsTransparent();

    @Override
    public boolean isLoading() {
        validateNativeResource();
        return nativeIsLoading();
    }

    private native boolean nativeIsLoading();

    @Override
    public UltralightSurface surface() {
        validateNativeResource();
        Object surface = nativeSurface();

        if (surface instanceof JNIUlBitmapSurface) {
            surface = new UltralightBitmapSurface((UlBitmapSurface) surface);
        } else if (surface instanceof JNIUlSurface) {
            return ((JNIUlSurface) surface).getDelegate();
        }

        return (UltralightSurface) surface;
    }

    private native Object nativeSurface();

    @Override
    public void loadHTML(String html, String url, boolean addToHistory) {
        validateNativeResource();
        nativeLoadHTML(html, url, addToHistory);
    }

    private native void nativeLoadHTML(String html, String url, boolean addToHistory);

    @Override
    public void loadURL(String url) {
        validateNativeResource();
        nativeLoadURL(url);
    }

    private native void nativeLoadURL(String url);

    @Override
    public void resize(long width, long height) {
        validateNativeResource();
        nativeResize(width, height);
    }

    private native void nativeResize(long width, long height);

    @Override
    public JSCJSGlobalContext lockJSContext() {
        validateNativeResource();
        return nativeLockJSContext();
    }

    private native net.gamatron.ujr.platform.jni.impl.javascript.JNIJSCJSGlobalContext nativeLockJSContext();

    @Override
    public String evaluateScript(String script) throws JavaScriptException {
        validateNativeResource();
        return nativeEvaluateScript(script);
    }

    private native String nativeEvaluateScript(String script) throws JavaScriptException;

    @Override
    public boolean canGoBack() {
        validateNativeResource();
        return nativeCanGoBack();
    }

    private native boolean nativeCanGoBack();

    @Override
    public boolean canGoForward() {
        validateNativeResource();
        return nativeCanGoForward();
    }

    private native boolean nativeCanGoForward();

    @Override
    public void goBack() {
        validateNativeResource();
        nativeGoBack();
    }

    private native void nativeGoBack();

    @Override
    public void goForward() {
        validateNativeResource();
        nativeGoForward();
    }

    private native void nativeGoForward();

    @Override
    public void goToHistoryOffset(int offset) {
        validateNativeResource();
        nativeGoToHistoryOffset(offset);
    }

    private native void nativeGoToHistoryOffset(int offset);

    @Override
    public void reload() {
        validateNativeResource();
        nativeReload();
    }

    private native void nativeReload();

    @Override
    public void stop() {
        validateNativeResource();
        nativeStop();
    }

    private native void nativeStop();

    @Override
    public void focus() {
        validateNativeResource();
        nativeFocus();
    }

    private native void nativeFocus();

    @Override
    public void unfocus() {
        validateNativeResource();
        nativeUnfocus();
    }

    private native void nativeUnfocus();

    @Override
    public boolean hasFocus() {
        validateNativeResource();
        return nativeHasFocus();
    }

    private native boolean nativeHasFocus();

    @Override
    public boolean hasInputFocus() {
        validateNativeResource();
        return nativeHasInputFocus();
    }

    private native boolean nativeHasInputFocus();

    @Override
    public void fireKeyEvent(UlKeyEvent event) {
        validateNativeResource();
        nativeFireKeyEvent(event);
    }

    private native void nativeFireKeyEvent(UlKeyEvent event);

    @Override
    public void fireMouseEvent(UlMouseEvent event) {
        validateNativeResource();
        nativeFireMouseEvent(event);
    }

    private native void nativeFireMouseEvent(UlMouseEvent event);

    @Override
    public void fireScrollEvent(UlScrollEvent event) {
        validateNativeResource();
        nativeFireScrollEvent(event);
    }

    private native void nativeFireScrollEvent(UlScrollEvent event);

    @Override
    public void setViewListener(UltralightViewListener listener) {
        validateNativeResource();
        nativeSetViewListener(listener == null ? null : new JNIUlViewListener(listener));
        viewListenerDelegate = listener;
    }

    private native void nativeSetViewListener(JNIUlViewListener listener);

    @Override
    public UltralightViewListener viewListener() {
        validateNativeResource();
        return viewListenerDelegate;
    }

    private native UltralightViewListener nativeViewListener();

    @Override
    public void setLoadListener(UltralightLoadListener listener) {
        validateNativeResource();
        nativeSetLoadListener(listener == null ? null : new JNIUlLoadListener(listener));
        loadListenerDelegate = listener;
    }

    private native void nativeSetLoadListener(JNIUlLoadListener listener);

    @Override
    public UltralightLoadListener loadListener() {
        validateNativeResource();
        return loadListenerDelegate;
    }

    private native UltralightLoadListener nativeLoadListener();

    @Override
    public void setNeedsPaint(boolean needsPaint) {
        validateNativeResource();
        nativeSetNeedsPaint(needsPaint);
    }

    private native void nativeSetNeedsPaint(boolean needsPaint);

    @Override
    public boolean needsPaint() {
        validateNativeResource();
        return nativeNeedsPaint();
    }

    private native boolean nativeNeedsPaint();

    @Override
    public void createLocalInspectorView() {
        validateNativeResource();
        nativeCreateLocalInspectorView();
    }

    private native void nativeCreateLocalInspectorView();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof JNIUlView)) return false;
        JNIUlView jniUlView = (JNIUlView) o;
        return identity == jniUlView.identity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(identity);
    }
    // BEGIN GENERATED SDK 2 ACCESSORS
    @Override public boolean executeEditingCommand(net.gamatron.ujr.api.config.UlEditorCommand command) { validateNativeResource(); return nativeSdk2ExecuteEditingCommand(java.util.Objects.requireNonNull(command).ordinal()); }
    private native boolean nativeSdk2ExecuteEditingCommand(int command);
    @Override public boolean canExecuteEditingCommand(net.gamatron.ujr.api.config.UlEditorCommand command) { validateNativeResource(); return nativeSdk2CanExecuteEditingCommand(java.util.Objects.requireNonNull(command).ordinal()); }
    private native boolean nativeSdk2CanExecuteEditingCommand(int command);
    @Override public boolean insertText(String text) { validateNativeResource(); return nativeSdk2InsertText(text); }
    private native boolean nativeSdk2InsertText(String text);
    @Override public boolean commitComposition(String text) { validateNativeResource(); return nativeSdk2CommitComposition(text); }
    private native boolean nativeSdk2CommitComposition(String text);
    @Override public boolean finishComposition() { validateNativeResource(); return nativeSdk2FinishComposition(); }
    private native boolean nativeSdk2FinishComposition();
    @Override public boolean cancelComposition() { validateNativeResource(); return nativeSdk2CancelComposition(); }
    private native boolean nativeSdk2CancelComposition();
    @Override public boolean hasComposition() { validateNativeResource(); return nativeSdk2HasComposition(); }
    private native boolean nativeSdk2HasComposition();
    @Override public long compositionCharacterCount() { validateNativeResource(); return nativeSdk2CompositionCharacterCount(); }
    private native long nativeSdk2CompositionCharacterCount();
    @Override public String textInRange(long start, long end) { validateNativeResource(); return nativeSdk2TextInRange(start, end); }
    private native String nativeSdk2TextInRange(long start, long end);
    @Override public boolean replaceTextInRange(long start, long end, String text) { validateNativeResource(); return nativeSdk2ReplaceTextInRange(start, end, text); }
    private native boolean nativeSdk2ReplaceTextInRange(long start, long end, String text);
    @Override public long displayId() { validateNativeResource(); return nativeSdk2DisplayId(); }
    private native long nativeSdk2DisplayId();
    @Override public void setDisplayId(long id) { validateNativeResource(); nativeSdk2SetDisplayId(id); }
    private native void nativeSdk2SetDisplayId(long id);
    @Override public boolean isSettled() { validateNativeResource(); return nativeSdk2IsSettled(); }
    private native boolean nativeSdk2IsSettled();
    @Override public void resize(long width, long height, double scale) { validateNativeResource(); nativeSdk2Resize(width, height, scale); }
    private native void nativeSdk2Resize(long width, long height, double scale);
    @Override public void setVisible(boolean visible) { validateNativeResource(); nativeSdk2SetVisible(visible); }
    private native void nativeSdk2SetVisible(boolean visible);
    @Override public boolean isVisible() { validateNativeResource(); return nativeSdk2IsVisible(); }
    private native boolean nativeSdk2IsVisible();
    @Override public void setMaxRenderFps(long fps) { validateNativeResource(); nativeSdk2SetMaxRenderFps(fps); }
    private native void nativeSdk2SetMaxRenderFps(long fps);
    @Override public long maxRenderFps() { validateNativeResource(); return nativeSdk2MaxRenderFps(); }
    private native long nativeSdk2MaxRenderFps();
    @Override public void setPreferredColorScheme(net.gamatron.ujr.api.config.UlColorScheme scheme) { validateNativeResource(); nativeSdk2SetPreferredColorScheme(java.util.Objects.requireNonNull(scheme).ordinal()); }
    private native void nativeSdk2SetPreferredColorScheme(int scheme);
    @Override public net.gamatron.ujr.api.config.UlColorScheme preferredColorScheme() { validateNativeResource(); return net.gamatron.ujr.api.config.UlColorScheme.values()[nativeSdk2PreferredColorScheme()]; }
    private native int nativeSdk2PreferredColorScheme();
    @Override public void setCompositorDebugInfoEnabled(boolean enabled) { validateNativeResource(); nativeSdk2SetCompositorDebugInfoEnabled(enabled); }
    private native void nativeSdk2SetCompositorDebugInfoEnabled(boolean enabled);
    @Override public boolean compositorDebugInfoEnabled() { validateNativeResource(); return nativeSdk2CompositorDebugInfoEnabled(); }
    private native boolean nativeSdk2CompositorDebugInfoEnabled();
    @Override public String renderTreeAsString(int flags) { validateNativeResource(); return nativeSdk2RenderTreeAsString(flags); }
    private native String nativeSdk2RenderTreeAsString(int flags);
    @Override public String pageSource() { validateNativeResource(); return nativeSdk2PageSource(); }
    private native String nativeSdk2PageSource();
    @Override public String dumpAsText(boolean childFrames) { validateNativeResource(); return nativeSdk2DumpAsText(childFrames); }
    private native String nativeSdk2DumpAsText(boolean childFrames);
    @Override public void cancelDownload(long id) { validateNativeResource(); nativeSdk2CancelDownload(id); }
    private native void nativeSdk2CancelDownload(long id);
    @Override public long damageVerifyMismatches() { validateNativeResource(); return nativeSdk2DamageVerifyMismatches(); }
    private native long nativeSdk2DamageVerifyMismatches();
    // END GENERATED SDK 2 ACCESSORS
}
