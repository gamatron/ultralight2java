package net.gamatron.ujr.platform.jni.wrapper.listener;

import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.listener.UltralightLoadListener;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import java.lang.ref.WeakReference;

public class JNIUlLoadListener {
    private final WeakReference<UltralightLoadListener> delegate;

    public JNIUlLoadListener(UltralightLoadListener delegate) {
        this.delegate = new WeakReference<>(delegate);
    }

    private UltralightLoadListener delegate() { return delegate.get(); }

    @NativeAccess
    public void onPageSettled(UltralightView view, String url) {
        UltralightLoadListener value = delegate(); if (value != null) value.onPageSettled(view, url);
    }

    @NativeAccess
    public void onBeginLoading(UltralightView view, long frameId, boolean isMainFrame, String url) {
        UltralightLoadListener value = delegate(); if (value != null) value.onBeginLoading(view, frameId, isMainFrame, url);
    }

    @NativeAccess
    public void onFinishLoading(UltralightView view, long frameId, boolean isMainFrame, String url) {
        UltralightLoadListener value = delegate(); if (value != null) value.onFinishLoading(view, frameId, isMainFrame, url);
    }

    @NativeAccess
    public void onFailLoading(
            UltralightView view,
            long frameId,
            boolean isMainFrame,
            String url,
            String description,
            String errorDomain,
            int errorCode
    ) {
        UltralightLoadListener value = delegate();
        if (value != null) value.onFailLoading(view, frameId, isMainFrame, url, description, errorDomain, errorCode);
    }

    @NativeAccess
    public void onWindowObjectReady(UltralightView view, long frameId, boolean isMainFrame, String url) {
        UltralightLoadListener value = delegate(); if (value != null) value.onWindowObjectReady(view, frameId, isMainFrame, url);
    }

    @NativeAccess
    public void onDOMReady(UltralightView view, long frameId, boolean isMainFrame, String url) {
        UltralightLoadListener value = delegate(); if (value != null) value.onDOMReady(view, frameId, isMainFrame, url);
    }

    @NativeAccess
    public void onUpdateHistory(UltralightView view) {
        UltralightLoadListener value = delegate(); if (value != null) value.onUpdateHistory(view);
    }
}
