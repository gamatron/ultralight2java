package net.gamatron.ujr.api.image;
import net.gamatron.ujr.api.UltralightPlatform;
import net.gamatron.ujr.api.bitmap.UltralightBitmap;
import net.gamatron.ujr.api.math.FloatRect;
/** Owning custom image. Use on the renderer thread. Registration and pages retain
 * independent references; close does not remove a registration. The application
 * owns GPU textures. */
public abstract class UltralightImageSource implements AutoCloseable {
    public static UltralightImageSource fromBitmap(UltralightBitmap bitmap) { return UltralightPlatform.instance().createImageSource(bitmap); }
    public static UltralightImageSource fromTexture(long width,long height,long textureId,FloatRect uv,UltralightBitmap bitmap) { return UltralightPlatform.instance().createImageSource(width,height,textureId,uv,bitmap); }
    public abstract long width();
    public abstract long height();
    public abstract long textureId();
    public abstract FloatRect textureUV();
    /** New owning backing bitmap reference, or null. Close when done. */
    public abstract UltralightBitmap bitmap();
    public abstract void invalidate();
    public abstract boolean isClosed();
    @Override public abstract void close();
}
