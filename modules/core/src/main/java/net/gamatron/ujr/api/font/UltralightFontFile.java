package net.gamatron.ujr.api.font;
import net.gamatron.ujr.api.UltralightPlatform;
import net.gamatron.ujr.api.util.UltralightBuffer;
/** Owning SDK FontFile; methods and close require its active environment thread. */
public interface UltralightFontFile extends AutoCloseable {
    static UltralightFontFile create(UltralightFontSource source) { return UltralightPlatform.instance().createFontFile(source); }
    static UltralightFontFile fromFilePath(String path) { return create(UltralightFontSource.fromFilePath(path)); }
    static UltralightFontFile fromFilePath(String path, int faceIndex) { return create(UltralightFontSource.fromFilePath(path, faceIndex)); }
    /** Takes an independent snapshot, so closing/changing the supplied buffer is safe. */
    static UltralightFontFile fromBuffer(UltralightBuffer buffer) { return fromBuffer(buffer, -1); }
    static UltralightFontFile fromBuffer(UltralightBuffer buffer, int faceIndex) {
        return create(UltralightFontSource.fromBuffer(java.util.Objects.requireNonNull(buffer, "buffer").asByteBuffer(), faceIndex));
    }
    boolean isInMemory();
    String filePath();
    /** New owning reference to the SDK buffer, or null for a path. Close when finished. */
    UltralightBuffer buffer();
    int faceIndex();
    long hash();
    boolean isClosed();
    @Override void close();
}
