package net.gamatron.ujr.platform.jni.wrapper.profiler;
import java.lang.ref.WeakReference;
import net.gamatron.ujr.api.profiler.UltralightProfiler;
import net.gamatron.ujr.core.util.RendererCallbackScope;
/** Native-owned adapter; the Java platform keeps the delegate alive. */
public final class JNIUlProfiler {
    private final WeakReference<UltralightProfiler> delegate;
    public JNIUlProfiler(UltralightProfiler delegate) { this.delegate = new WeakReference<>(delegate); }
    private void invoke(java.util.function.Consumer<UltralightProfiler> callback) {
        var target = delegate.get(); if (target == null) return;
        RendererCallbackScope.enter();
        try { callback.accept(target); } finally { RendererCallbackScope.leave(); }
    }
    public void beginScope(String name) { invoke(target -> target.beginScope(name)); }
    public void endScope() { invoke(UltralightProfiler::endScope); }
    public void beginFrame(long id) { invoke(target -> target.beginFrame(id)); }
    public void endFrame() { invoke(UltralightProfiler::endFrame); }
    public void emitEvent(String name, String detail) { invoke(target -> target.emitEvent(name, detail)); }
    public void emitCounter(String name, long value) { invoke(target -> target.emitCounter(name, value)); }
    public long beginEvent(String name, String detail) {
        var target = delegate.get(); if (target == null) return 0;
        RendererCallbackScope.enter();
        try { return target.beginEvent(name, detail); } finally { RendererCallbackScope.leave(); }
    }
    public void endEvent(long id) { invoke(target -> target.endEvent(id)); }
}
