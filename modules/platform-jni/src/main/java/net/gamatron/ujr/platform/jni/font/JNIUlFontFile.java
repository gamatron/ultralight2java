package net.gamatron.ujr.platform.jni.font;
import net.gamatron.ujr.api.font.*;
import net.gamatron.ujr.api.util.UltralightBuffer;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.gc.*;
public final class JNIUlFontFile implements UltralightFontFile, NativeResource {
    @NativeAccess private long handle;
    @NativeAccess private long collector;
    public static JNIUlFontFile create(UltralightFontSource source) {
        ObjectCollector.enterNativeBoundary(); return nativeCreate(java.util.Objects.requireNonNull(source,"source"));
    }
    private static native JNIUlFontFile nativeCreate(UltralightFontSource source);
    @Override public boolean isInMemory() { validateNativeResource(); return nativeIsInMemory(); }
    private native boolean nativeIsInMemory();
    @Override public String filePath() { validateNativeResource(); return nativeFilePath(); }
    private native String nativeFilePath();
    @Override public UltralightBuffer buffer() { validateNativeResource(); return nativeBuffer(); }
    private native UltralightBuffer nativeBuffer();
    @Override public int faceIndex() { validateNativeResource(); return nativeFaceIndex(); }
    private native int nativeFaceIndex();
    @Override public long hash() { validateNativeResource(); return nativeHash(); }
    private native long nativeHash();
    @Override public boolean isClosed() { return collector == 0; }
    @Override public boolean isNativeResourceClosed() { return isClosed(); }
    @Override public long nativeCollectorHandle() { return collector; }
    @Override public void invalidateNativeResource() { handle = 0; collector = 0; }
    @Override public void close() { if (collector != 0) ObjectCollector.dispose(this, collector); }
}
