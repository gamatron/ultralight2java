package net.gamatron.ujr.platform.jni.wrapper.listener;

import java.lang.ref.WeakReference;
import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.editor.EditableState;
import net.gamatron.ujr.api.listener.UltralightEditorListener;
import net.gamatron.ujr.platform.jni.impl.JNIUlView;

/** Native keeps this adapter; weak links allow a View/listener cycle to be collected. */
public final class JNIUlEditorListener {
    private final WeakReference<JNIUlView> owner;
    private final WeakReference<UltralightEditorListener> delegate;
    public JNIUlEditorListener(JNIUlView owner, UltralightEditorListener delegate) {
        this.owner = new WeakReference<>(owner); this.delegate = new WeakReference<>(delegate);
    }
    public void onChangeEditableState(EditableState state) {
        var view = owner.get(); var listener = delegate.get();
        if (view != null && !view.isNativeResourceClosed() && listener != null) listener.onChangeEditableState(new UltralightView(view), state);
    }
    public void onUpdateComposition() {
        var view = owner.get(); var listener = delegate.get();
        if (view != null && !view.isNativeResourceClosed() && listener != null) listener.onUpdateComposition(new UltralightView(view));
    }
    public void onDiscardComposition() {
        var view = owner.get(); var listener = delegate.get();
        if (view != null && !view.isNativeResourceClosed() && listener != null) listener.onDiscardComposition(new UltralightView(view));
    }
}
