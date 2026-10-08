package net.gamatron.ujr.platform.jni.wrapper.listener;

import java.lang.ref.WeakReference;
import java.util.concurrent.atomic.AtomicBoolean;
import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.listener.*;
import net.gamatron.ujr.platform.jni.impl.JNIUlView;

public final class JNIUlNetworkListener {
    private final WeakReference<JNIUlView> owner;
    private final WeakReference<UltralightNetworkListener> delegate;
    public JNIUlNetworkListener(JNIUlView owner, UltralightNetworkListener delegate) { this.owner = new WeakReference<>(owner); this.delegate = new WeakReference<>(delegate); }
    public record Decision(boolean allow, String pinnedPublicKey) {}
    public Decision onNetworkRequest(String url, String host, String protocol, String method, String origin, String userAgent) {
        var view = owner.get(); var listener = delegate.get();
        if (view == null || view.isNativeResourceClosed() || listener == null) return new Decision(false, null);
        var active = new AtomicBoolean(true);
        var request = new UltralightNetworkRequest(url, host, protocol, method, origin, userAgent, active::get);
        try { return new Decision(listener.onNetworkRequest(new UltralightView(view), request), request.pinnedPublicKey()); }
        finally { active.set(false); }
    }
}
