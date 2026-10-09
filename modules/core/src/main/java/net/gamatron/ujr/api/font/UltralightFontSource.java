package net.gamatron.ujr.api.font;

import java.nio.ByteBuffer;
import java.util.Objects;
/** Immutable font description safe to return from concurrent SDK font-loader callbacks. */
public final class UltralightFontSource {
    private final String path;
    private final byte[] bytes;
    private final int faceIndex;
    private UltralightFontSource(String path, byte[] bytes, int faceIndex) {
        if (faceIndex < -1) throw new IllegalArgumentException("faceIndex must be -1 or nonnegative");
        this.path = path; this.bytes = bytes == null ? null : bytes.clone(); this.faceIndex = faceIndex;
    }
    public static UltralightFontSource fromFilePath(String path) { return fromFilePath(path, -1); }
    public static UltralightFontSource fromFilePath(String path, int faceIndex) {
        Objects.requireNonNull(path, "path");
        if (path.isEmpty() || path.indexOf(0) >= 0) throw new IllegalArgumentException("Invalid font path");
        return new UltralightFontSource(path, null, faceIndex);
    }
    /** Snapshots the remaining bytes without moving the caller's position. */
    public static UltralightFontSource fromBuffer(ByteBuffer buffer) { return fromBuffer(buffer, -1); }
    public static UltralightFontSource fromBuffer(ByteBuffer buffer, int faceIndex) {
        var data = Objects.requireNonNull(buffer, "buffer").duplicate();
        byte[] bytes = new byte[data.remaining()]; data.get(bytes);
        return new UltralightFontSource(null, bytes, faceIndex);
    }
    public String filePath() { return path == null ? "" : path; }
    public byte[] bytes() { return bytes == null ? null : bytes.clone(); }
    public int faceIndex() { return faceIndex; }
    public boolean isInMemory() { return bytes != null; }
}
