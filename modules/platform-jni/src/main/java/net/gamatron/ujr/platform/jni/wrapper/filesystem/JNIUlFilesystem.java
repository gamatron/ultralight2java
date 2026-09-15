package net.gamatron.ujr.platform.jni.wrapper.filesystem;

import net.gamatron.ujr.api.filesystem.UltralightFilesystem;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.wrapper.buffer.JNIUlDelegatedBuffer;

import java.io.IOException;
import java.lang.ref.WeakReference;

public class JNIUlFilesystem {
    private final WeakReference<UltralightFilesystem> delegate;

    public JNIUlFilesystem(UltralightFilesystem delegate) {
        this.delegate = new WeakReference<>(delegate);
    }

    private UltralightFilesystem delegate() throws IOException {
        UltralightFilesystem value = delegate.get();
        if (value == null) throw new IOException("Filesystem has been detached");
        return value;
    }

    @NativeAccess
    public boolean fileExists(String path) {
        try { return delegate().fileExists(path); } catch (IOException ignored) { return false; }
    }

    @NativeAccess
    String getFileMimeType(String path) {
        try { return delegate().getFileMimeType(path); } catch (IOException ignored) { return null; }
    }

    @NativeAccess
    String getFileCharset(String path) {
        try { return delegate().getFileCharset(path); } catch (IOException ignored) { return null; }
    }

    @NativeAccess
    JNIUlDelegatedBuffer openFile(String path) throws IOException {
        return new JNIUlDelegatedBuffer(delegate().openFile(path));
    }
}
