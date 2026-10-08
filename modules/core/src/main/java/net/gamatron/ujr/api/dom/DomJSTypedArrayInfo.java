package net.gamatron.ujr.api.dom;

/** Copied native bytes and metadata for a typed array. Bytes use native byte order.
 * A detached array has null bytes and zero lengths; an empty live array has empty bytes.
 * Reading this snapshot makes the underlying SDK ArrayBuffer non-detachable.
 */
public record DomJSTypedArrayInfo(int type, byte[] bytes, long length, long byteLength, long byteOffset) {
    public DomJSTypedArrayInfo { bytes = bytes == null ? null : bytes.clone(); }
    @Override public byte[] bytes() { return bytes == null ? null : bytes.clone(); }
}
