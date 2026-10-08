package net.gamatron.ujr.platform.jni.image;
import net.gamatron.ujr.api.image.UltralightImageSource;
import net.gamatron.ujr.api.bitmap.UltralightBitmap;
import net.gamatron.ujr.api.math.FloatRect;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.gc.NativeResource;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;
import net.gamatron.ujr.platform.jni.impl.JNIUlBitmap;
import java.lang.ref.Reference;
import java.util.Objects;
public final class JNIUlImageSource extends UltralightImageSource implements NativeResource {
    @NativeAccess private long handle;
    @NativeAccess private long collector;
    private JNIUlImageSource() { throw new UnsupportedOperationException("Native allocation only"); }
    private static JNIUlBitmap checkedBitmap(UltralightBitmap bitmap) {
        if (bitmap == null) return null;
        if (!(bitmap.backend() instanceof JNIUlBitmap)) throw new IllegalArgumentException("Bitmap belongs to another provider");
        var value = (JNIUlBitmap)bitmap.backend(); value.validateNativeResource(); return value;
    }
    public static UltralightImageSource create(UltralightBitmap bitmap) {
        Objects.requireNonNull(bitmap,"bitmap");
        try { return nativeCreateBitmap(checkedBitmap(bitmap)); } finally { Reference.reachabilityFence(bitmap); }
    }
    private static native JNIUlImageSource nativeCreateBitmap(JNIUlBitmap bitmap);
    public static UltralightImageSource create(long width,long height,long textureId,FloatRect uv,UltralightBitmap bitmap) {
        ObjectCollector.enterNativeBoundary(); Objects.requireNonNull(uv,"uv");
        for (long value : new long[]{width,height,textureId}) if (value <= 0 || value > 0xffffffffL) throw new IllegalArgumentException("Dimensions and texture ID must be nonzero uint32");
        for (float value : new float[]{uv.left(),uv.top(),uv.right(),uv.bottom()}) if (!Float.isFinite(value)) throw new IllegalArgumentException("UV must be finite");
        try { return nativeCreateTexture(width,height,textureId,uv.left(),uv.top(),uv.right(),uv.bottom(),checkedBitmap(bitmap)); } finally { Reference.reachabilityFence(bitmap); }
    }
    private static native JNIUlImageSource nativeCreateTexture(long width,long height,long textureId,float left,float top,float right,float bottom,JNIUlBitmap bitmap);
    @Override public long width() { validateNativeResource(); return nativeWidth(); }
    private native long nativeWidth();
    @Override public long height() { validateNativeResource(); return nativeHeight(); }
    private native long nativeHeight();
    @Override public long textureId() { validateNativeResource(); return nativeTextureId(); }
    private native long nativeTextureId();
    @Override public FloatRect textureUV() { validateNativeResource(); return nativeTextureUV(); }
    private native FloatRect nativeTextureUV();
    @Override public void invalidate() { validateNativeResource(); nativeInvalidate(); }
    private native void nativeInvalidate();
    @Override public UltralightBitmap bitmap() { validateNativeResource(); var value = nativeBitmap(); return value == null ? null : new UltralightBitmap(value); }
    private native JNIUlBitmap nativeBitmap();
    @Override public boolean isClosed() { return collector == 0; }
    @Override public boolean isNativeResourceClosed() { return isClosed(); }
    @Override public long nativeCollectorHandle() { return collector; }
    @Override public void invalidateNativeResource() { handle = 0; collector = 0; }
    @Override public void close() { if (collector != 0) ObjectCollector.dispose(this,collector); }
}
