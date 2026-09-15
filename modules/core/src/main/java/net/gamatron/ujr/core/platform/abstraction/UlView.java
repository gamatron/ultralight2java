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
}
