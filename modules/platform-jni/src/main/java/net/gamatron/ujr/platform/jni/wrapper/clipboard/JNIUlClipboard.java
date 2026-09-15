package net.gamatron.ujr.platform.jni.wrapper.clipboard;

import net.gamatron.ujr.api.clipboard.UltralightClipboard;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;

public class JNIUlClipboard {
    private final UltralightClipboard delegate;

    public JNIUlClipboard(UltralightClipboard delegate) {
        this.delegate = delegate;
    }

    @NativeAccess
    public void clear() {
        delegate.clear();
    }

    @NativeAccess
    public String readPlainText() {
        return delegate.readPlainText();
    }

    @NativeAccess
    public void writePlainText(String text) {
        delegate.writePlainText(text);
    }
}
