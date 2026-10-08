# ImageSource

`UltralightImageSource.fromBitmap(bitmap)` and `fromTexture(width, height,
textureId, uv, backingBitmap)` expose native pixels through SDK image sources.
The platform provides `addImageSource`, `getImageSource` and `removeImageSource`.
All calls, including close, require the owning renderer/environment thread.
Texture IDs are nonzero uint32 values in Java longs, reserved by the GPU driver;
UV coordinates are copied finite floats. The application owns external textures.
An optional backing bitmap makes a texture source usable on CPU views.

Create a UTF-8 asset with these two lines (an ending newline is supported):

```text
IMGSRC-V1
portrait
```

Reference it with `<img src="portrait.imgsrc">`, then register under `portrait`.
After writing pixels, unlock the bitmap and call `source.invalidate()`.
See the SDK [custom texture documentation](https://ultralig.ht/docs/2.0/displaying-custom-textures).

## Ownership

Creation retains the bitmap; registration retains the image. Closing the input
bitmap/source wrappers does not invalidate their registered pixels. Provider
lookup and `source.bitmap()` return **new owning references**, which callers
close independently. This uses C++ RefPtr APIs rather than the C API's transient
borrowed bitmap/image slots; it does not cast a C++ bitmap to an opaque ULBitmap.
Closing a source does not unregister it. Explicitly remove registrations when no
longer needed; platform shutdown also removes registrations made through that
platform. Environment cleanup invalidates outstanding Java wrappers.

## SDK 2.0.0-beta.2 behavior

Use ASCII identifiers in imgsrc assets. Unicode identifiers round-trip through
the provider, but this SDK's imgsrc decoder does not resolve a UTF-8 identifier
containing a horse emoji. A direct C++ rendering probe reproduces this without
JNI. No lossy conversion is applied by the binding.

Existing decoded images retain the original ImageSource when a registration is
removed/re-added. A newly loaded image URL (for example a generation query)
resolves the replacement. Update an existing image's backing pixels and invalidate
that source for live content changes. This behavior was also reproduced directly
against SDK C++ APIs; the adapter does not promise to retarget cached images.

## Verification

`DOMTest` verifies CPU framebuffer red → blue on invalidation and green after
loading a replacement under a new URL, texture-backed CPU fallback, copied UV,
full uint32 texture IDs, null optional bitmaps, Unicode registry lookups,
independent acquired references, closed handles, wrong-thread rejection,
navigation and padded surface storage. The page-script JavaScript example also
renders and updates a registered image. `build/sdk2-image-source-native-probe.log`
records the SDK-only decoder/replacement results. The test also exposed and
repaired the previously missing JNI `Bitmap.nativeUnlockPixels` implementation.

External GPU texture binding/sampling through ImageSource has not been exercised
by this CPU test. The separate GPU smoke exercises the SDK 2 GPU adapter.
C++-only ImageSource/Provider listener hooks are not part of CAPI_ImageSource.h
and are not exposed by this Java API.
