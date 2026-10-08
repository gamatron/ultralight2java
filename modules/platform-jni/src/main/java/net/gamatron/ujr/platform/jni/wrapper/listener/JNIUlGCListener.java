package net.gamatron.ujr.platform.jni.wrapper.listener;
import java.lang.ref.WeakReference;
import net.gamatron.ujr.api.config.UlCodeDropMode;
import net.gamatron.ujr.api.listener.*;
import net.gamatron.ujr.platform.jni.impl.JNIUlRenderer;
import net.gamatron.ujr.core.util.RendererCallbackScope;
/** Native-owned adapter with weak Java owner/delegate links. */
public final class JNIUlGCListener {
    private final WeakReference<JNIUlRenderer> owner;
    private final WeakReference<UltralightGCListener> delegate;
    public JNIUlGCListener(JNIUlRenderer owner, UltralightGCListener delegate) {
        this.owner = new WeakReference<>(owner); this.delegate = new WeakReference<>(delegate);
    }
    private UltralightGCListener listener() {
        var renderer = owner.get(); return renderer == null || renderer.isNativeResourceClosed() ? null : delegate.get();
    }
    public boolean onRequestGC(double pressure, double age, long heap, int mode) {
        var target = listener(); if (target == null) return true;
        RendererCallbackScope.enter();
        try { return target.onRequestGC(new UltralightGCInfo(pressure, age, heap), UlCodeDropMode.values()[mode]); }
        finally { RendererCallbackScope.leave(); }
    }
    public void onPressureChanged(double pressure, double age, long heap) {
        var target = listener(); if (target == null) return;
        RendererCallbackScope.enter();
        try { target.onPressureChanged(new UltralightGCInfo(pressure, age, heap)); }
        finally { RendererCallbackScope.leave(); }
    }
    public void onCollectComplete(double pressure, double age, long heap, int mode, double duration, long reclaimed) {
        var target = listener(); if (target == null) return;
        RendererCallbackScope.enter();
        try { target.onCollectComplete(new UltralightGCInfo(pressure, age, heap), UlCodeDropMode.values()[mode], duration, reclaimed); }
        finally { RendererCallbackScope.leave(); }
    }
}
