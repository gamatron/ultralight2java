package net.gamatron.ujr.platform.jni.wrapper.thread;
import java.lang.ref.WeakReference;
import net.gamatron.ujr.api.thread.UltralightThreadFactory;
import net.gamatron.ujr.core.util.RendererCallbackScope;
/** Native bridge; platform retains the delegate through native cleanup. */
public final class JNIUlThreadFactory {
    private final WeakReference<UltralightThreadFactory> delegate;
    public JNIUlThreadFactory(UltralightThreadFactory delegate) { this.delegate = new WeakReference<>(delegate); }
    public void createThread(long handle, String name, int type) {
        var request = new JNIUlThreadRequest(handle, name, type);
        RendererCallbackScope.enter();
        try { var target = delegate.get(); if (target == null) request.startNativeThread(); else target.createThread(request); }
        finally { request.expire(); RendererCallbackScope.leave(); }
    }
}
