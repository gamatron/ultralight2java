# SDK 2 bitmap additions

`UltralightBitmap.formatInfo(format)` queries native `GetBitmapFormatInfo` and
returns a copied `UlBitmapFormatInfo` (block width, height and byte size).
`isCompressedFormat(format)` queries the native format predicate; the existing
UlBitmapFormat convenience geometry remains available without an active runtime.
`bitmap.isCompressed()` queries the actual SDK bitmap. `maxDimension()` exposes
SDK Bitmap::MaxDimension (16384 for the pinned version).

Dimensioned JNI factories reject negative/over-limit dimensions and alignment
values outside uint32 instead of truncating Java longs. A null SDK allocation
throws a native exception before attaching a collector or dereferencing it.
This also protects other callers of the native Bitmap wrapper.

`bitmap.encodePNG()` calls native EncodePNG with both conversion flags enabled;
`encodePNG(convertToRGBA, convertToStraightAlpha)` exposes each flag separately.
The result is a new owning `UltralightBuffer`, or null when the SDK encoder fails.
Close it when done. Its storage is independent of the source bitmap and remains
valid after that bitmap is closed, until the buffer/environment is closed.
Calls require the owning active environment thread, like other bitmap methods.

BGRA-to-RGBA conversion swaps the color channels expected by PNG. Straight-alpha
conversion unpremultiplies RGB for semitransparent pixels; callers preparing their
own RGBA/straight-alpha storage can disable the corresponding flags.

`DOMTest` uses an independent Java ImageIO decoder to verify PNG signatures,
dimensions, opaque red and semitransparent blue pixels, both conversion flags,
independent buffer lifetime and closed-handle rejection. It also checks native
metadata for all ten formats, actual BC1 block storage/compression state, and
out-of-bound dimension rejection. This is storage/encoding evidence; it does not
claim compressed GPU texture rendering or paid DDS decoding.

The existing PNG example saves its rendered page through EncodePNG rather than
native file I/O. Verification logs are recorded in docs/VERIFICATION.md.
