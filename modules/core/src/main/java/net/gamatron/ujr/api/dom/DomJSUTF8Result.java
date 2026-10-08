package net.gamatron.ujr.api.dom;

/** One SDK conversion attempt. Bytes are present only on success; length is the required capacity. */
public record DomJSUTF8Result(boolean success, byte[] bytes, long length) {
    public DomJSUTF8Result { bytes = bytes.clone(); }
    @Override public byte[] bytes() { return bytes.clone(); }
}
