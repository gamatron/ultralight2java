package net.gamatron.ujr.platform.jni.wrapper.listener;

import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.cursor.UlCursor;
import net.gamatron.ujr.api.listener.UlMessageLevel;
import net.gamatron.ujr.api.listener.UlMessageSource;
import net.gamatron.ujr.api.listener.UltralightViewListener;
import net.gamatron.ujr.api.math.IntRect;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.impl.JNIUlView;
import java.lang.ref.WeakReference;

public class JNIUlViewListener {
    private final WeakReference<UltralightViewListener> delegate;

    public JNIUlViewListener(UltralightViewListener delegate) {
        this.delegate = new WeakReference<>(delegate);
    }

    private UltralightViewListener delegate() {
        return delegate.get();
    }

    @NativeAccess
    public void onChangeTitle(UltralightView view, String title) {
        UltralightViewListener value = delegate(); if (value != null) value.onChangeTitle(view, title);
    }

    @NativeAccess
    public void onChangeURL(UltralightView view, String url) {
        UltralightViewListener value = delegate(); if (value != null) value.onChangeURL(view, url);
    }

    @NativeAccess
    public void onChangeTooltip(UltralightView view, String tooltip) {
        UltralightViewListener value = delegate(); if (value != null) value.onChangeTooltip(view, tooltip);
    }

    @NativeAccess
    public void onChangeCursor(UltralightView view, UlCursor cursor) {
        UltralightViewListener value = delegate(); if (value != null) value.onChangeCursor(view, cursor);
    }

    @NativeAccess
    public void onAddConsoleMessage(
            UltralightView view,
            UlMessageSource source,
            UlMessageLevel level,
            String message,
            long lineNumber,
            long columnNumber,
            String sourceId
    ) {
        UltralightViewListener value = delegate();
        if (value != null) value.onAddConsoleMessage(view, source, level, message, lineNumber, columnNumber, sourceId);
    }

    @NativeAccess
    public JNIUlView onCreateChildView(
            UltralightView view,
            String openerUrl,
            String targetUrl,
            boolean isPopup,
            IntRect popupRect
    ) {
        UltralightViewListener value = delegate();
        if (value == null) return null;
        UltralightView child = value.onCreateChildView(view, openerUrl, targetUrl, isPopup, popupRect);
        return child == null ? null : (JNIUlView) child.getImplementation();
    }

    @NativeAccess
    public JNIUlView onCreateInspectorView(UltralightView view, boolean isLocal, String inspectedUrl) {
        UltralightViewListener value = delegate();
        if (value == null) return null;
        UltralightView inspector = value.onCreateInspectorView(view, isLocal, inspectedUrl);
        return inspector == null ? null : (JNIUlView) inspector.getImplementation();
    }

    @NativeAccess
    public void onRequestClose(UltralightView view) {
        UltralightViewListener value = delegate(); if (value != null) value.onRequestClose(view);
    }
}
