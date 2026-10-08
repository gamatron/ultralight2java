package net.gamatron.ujr.platform.jni.wrapper.listener;

import java.lang.ref.WeakReference;
import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.listener.UltralightDownloadListener;
import net.gamatron.ujr.platform.jni.impl.JNIUlView;

/** Native-owned adapter with weak links to the Java View and delegate. */
public final class JNIUlDownloadListener {
    private final WeakReference<JNIUlView> owner;
    private final WeakReference<UltralightDownloadListener> delegate;
    public JNIUlDownloadListener(JNIUlView owner, UltralightDownloadListener delegate) { this.owner = new WeakReference<>(owner); this.delegate = new WeakReference<>(delegate); }
    public long nextDownloadId() {
        var view = owner.get(); var listener = delegate.get();
        return view == null || view.isNativeResourceClosed() || listener == null ? 0 : listener.nextDownloadId(new UltralightView(view));
    }
    public boolean onRequestDownload(long id, String url) {
        var view = owner.get(); var listener = delegate.get();
        return view != null && !view.isNativeResourceClosed() && listener != null && listener.onRequestDownload(new UltralightView(view), id, url);
    }
    public void onBeginDownload(long id, String url, String filename, long length) {
        var view = owner.get(); var listener = delegate.get();
        if (view != null && !view.isNativeResourceClosed() && listener != null) listener.onBeginDownload(new UltralightView(view), id, url, filename, length);
    }
    public void onReceiveDataForDownload(long id, byte[] data) {
        var view = owner.get(); var listener = delegate.get();
        if (view != null && !view.isNativeResourceClosed() && listener != null) listener.onReceiveDataForDownload(new UltralightView(view), id, data);
    }
    public void onFinishDownload(long id) {
        var view = owner.get(); var listener = delegate.get();
        if (view != null && !view.isNativeResourceClosed() && listener != null) listener.onFinishDownload(new UltralightView(view), id);
    }
    public void onFailDownload(long id) {
        var view = owner.get(); var listener = delegate.get();
        if (view != null && !view.isNativeResourceClosed() && listener != null) listener.onFailDownload(new UltralightView(view), id);
    }
}
