package net.gamatron.ujr.platform.jni.wrapper.clipboard;

import net.gamatron.ujr.api.clipboard.UltralightClipboard;
import net.gamatron.ujr.api.clipboard.ClipboardData;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import java.lang.ref.WeakReference;

public class JNIUlClipboard {
    private final WeakReference<UltralightClipboard> delegate;

    public JNIUlClipboard(UltralightClipboard delegate) {
        this.delegate = new WeakReference<>(delegate);
    }

    @NativeAccess
    public ClipboardData read() {
        UltralightClipboard value = delegate.get(); return value == null ? ClipboardData.empty() : value.read();
    }

    @NativeAccess
    public void write(ClipboardData data) {
        UltralightClipboard value = delegate.get(); if (value != null) value.write(data);
    }

    @NativeAccess
    public void clear() {
        UltralightClipboard value = delegate.get(); if (value != null) value.clear();
    }

    @NativeAccess
    public String readPlainText() {
        UltralightClipboard value = delegate.get(); return value == null ? "" : value.readPlainText();
    }

    @NativeAccess
    public void writePlainText(String text) {
        UltralightClipboard value = delegate.get(); if (value != null) value.writePlainText(text);
    }
}
