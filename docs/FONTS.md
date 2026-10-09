# SDK 2 FontFile and FontLoader

UltralightFontFile owns a native FontFile reference. fromFilePath/fromBuffer have
both default (-1) and explicit face-index overloads. A nonnegative index selects
a face in a collection; -1 lets the SDK choose the closest face. Invalid indices
below -1 and empty/NUL paths are rejected. Methods and close require the owning
active environment thread. filePath() copies its string, hash() returns uint32 as
a nonnegative long, and buffer() returns a new owning buffer reference (null for
a path). That buffer remains usable after closing the font file.

Buffer inputs are snapshots of remaining bytes; caller positions are preserved.
Mutation/closure of the original input cannot invalidate the font. This deliberately
uses copies rather than exposing borrowed pixel/data storage across SDK threads.
UltralightFontSource is an immutable path/byte description with a face index.
Byte data is defensively copied, including its bytes() accessor.

UltralightPlatform.setFontLoader() installs three callbacks: fallbackFont(),
fallbackFontForCharacters(text, weight, italic), and load(family, weight, italic).
Install or clear it before creating the renderer. load returns an immutable
UltralightFontSource, or null to try another family. The native adapter creates the
SDK FontFile on the requesting thread, so callbacks never need owner-thread JNI
handles. Methods may overlap on renderer and SDK worker threads; delegates must
be thread-safe. Native method/source IDs are resolved at installation, and callback
strings/data are copied. Original Java callback failures reach the next JNI
boundary rather than unwinding into the SDK. Protected callbacks reject closing
the environment/renderer or replacing the loader. Platform retains the Java
callback delegate through native renderer shutdown, then detaches the loader.
usePlatformFontLoader() restores the built-in loader before renderer creation;
fontLoader() returns the installed Java delegate, or null for the built-in/none.

For a fixed bundled font, create one immutable source before installation:

```java
var font = UltralightFontSource.fromBuffer(ByteBuffer.wrap(fontBytes), 0);
platform.setFontLoader(new UltralightFontLoader() {
    public String fallbackFont() { return "BundledFont"; }
    public String fallbackFontForCharacters(String text, int weight, boolean italic) {
        return "BundledFont";
    }
    public UltralightFontSource load(String family, int weight, boolean italic) {
        return font;
    }
});
```

A real loader should choose a source/face that covers the requested characters
and closest weight/style. The single-source example relies on SDK synthesis.

DOMTest checks path/Unicode, face indices, default selection, unsigned/path hash,
buffer snapshots, closed handles and owning buffer survival. Its tiny synthetic
collection file tests metadata, not font parsing. FilesystemWorkerTest loads an
actual system font through the custom in-memory loader, verifies glyph ink in the
CPU framebuffer and exact callback exception identity. Windows uses cambria.ttc
face 1; Linux uses DejaVuSans.ttf face 0. Linux/macOS font lookup differs by system.
All 6 Windows and Linux JNI tests passed. macOS font runtime remains unverified.
See FONT_BINDING_COVERAGE.txt and VERIFICATION.md for evidence and API scope.
