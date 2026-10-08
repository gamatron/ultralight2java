# SDK 2 GCListener

`UltralightRenderer.setGCListener`, `gcListener`, and `gcStatus` expose the
SDK's GC observation API. A listener receives copied `UltralightGCInfo` values:
pressure, milliseconds since the last full collection, and heap bytes. Unsigned
64-bit byte counts use a Java long bit pattern (use unsigned helpers if needed).
`UlCodeDropMode` maps the SDK's Nothing/Linked/All declaration order.

Callbacks run during `renderer.update()` on its owner thread. `onRequestGC`
returns true to call SDK CollectNow immediately, or false to defer/skip it;
applications may schedule the existing `collectNow(mode, sync)` API themselves.
The default returns true. `onPressureChanged` reports threshold crossings;
`onCollectComplete` copies mode, duration and reclaimed bytes. Background
collections are not reported by this SDK listener.

The renderer retains the Java delegate. Its native-owned bridge holds weak Java
owner/delegate links, avoiding a native-rooted Java renderer cycle. Native
callbacks retain the adapter during invocation and route failures through the
existing JNI callback-error boundary. An exceptional request defers collection.
Closing the renderer clears the SDK listener before releasing the renderer and
releases its Java delegate.

The SDK explicitly prohibits detaching/destroying this listener inside a GC
callback. A callback scope therefore rejects listener replacement/removal,
renderer close and environment close before mutating lifecycle state. The scope
is released in finally, including callback exceptions. Environment close checks
this condition before its own cleanup/finally path, so a rejected close leaves
the active environment usable.

This feature requires a Pro SDK with GC_LISTENER enabled. With the bundled Free
SDK, non-null installation and gcStatus throw UnsupportedOperationException;
null removal is accepted and gcListener remains null. No placeholder heap data
or silently inactive installed listener is returned.

Verification distinguishes available proof:

- Free SDK native build and runtime feature rejection pass.
- The existing DOM fixture exercises all three Java adapter callback contracts,
  copied data/mode values, unsigned-bit-pattern counts, collection decisions,
  original exceptions and lifecycle guards using a live renderer/environment.
  This is a Java adapter harness; Free SDK cannot deliver native GC callbacks.
- build/sdk2-gc-listener-pro-syntax.log checks the conditional native adapter and
  renderer plumbing against the SDK declarations with GC_LISTENER enabled in a
  temporary forced include. The vendor headers are unchanged. This proves
  compilation, not linking/runtime behavior against a Pro SDK.

Native GC notifications, pressure thresholds and collection timing still need
an enabled Pro SDK for live verification.
