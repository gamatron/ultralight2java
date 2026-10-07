package net.gamatron.ujr.api.gpu;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Immutable snapshot. IDs belong to the installed driver; texture storage may be padded. */
public final class UltralightRenderTarget {
    public final boolean empty;
    public final int width, height, textureId, textureWidth, textureHeight, format, renderBufferId;
    public final float u0, v0, u1, v1;
    public UltralightRenderTarget(byte[] packed) {
        if (packed.length != 42) throw new IllegalArgumentException("Invalid 2.0.0-beta.2 render target");
        ByteBuffer b = ByteBuffer.wrap(packed).order(ByteOrder.nativeOrder());
        empty = b.get() != 0;
        width = b.getInt(); height = b.getInt(); textureId = b.getInt();
        textureWidth = b.getInt(); textureHeight = b.getInt(); format = Byte.toUnsignedInt(b.get());
        u0 = b.getFloat(); v0 = b.getFloat(); u1 = b.getFloat(); v1 = b.getFloat();
        renderBufferId = b.getInt();
    }
}
