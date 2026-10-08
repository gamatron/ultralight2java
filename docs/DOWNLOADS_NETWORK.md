# SDK 2 downloads and network policy

`view.setDownloadListener(listener)` installs an `UltralightDownloadListener`.
The listener supplies a unique unsigned 32-bit ID, accepts or denies a download,
receives its URL/filename/expected byte length, receives copied `byte[]` chunks,
then receives finish or failure. Every callback uses the original Java View
backend on the renderer thread. Unknown content lengths are passed through from
the SDK as signed `long` values. The SDK does not write files; save the chunks
yourself. Byte snapshots remain valid after callback return and navigation.

`view.cancelDownload(id)` stops further data and reports failure. IDs use Java
`long` so the full uint32 range is preserved; invalid returned IDs are rejected
at the callback boundary and their request is not accepted. SDK callbacks never
unwind a Java exception through C++; the original error reaches the Java/native
boundary. A request callback failure rejects that request.

`downloadListener()` returns the current Java delegate. Passing null removes it.
The backend keeps the delegate alive, while the native adapter holds weak links
to the backend and delegate. Listener replacement and View close detach the SDK
listener. Native callback frames hold their listener and View alive, supporting
replacement or close during a callback.

`view.setNetworkListener(listener)` installs an `UltralightNetworkListener`.
It receives copied URL, host, protocol, HTTP method, origin and user-agent fields
in an `UltralightNetworkRequest`. Returning false blocks the request. Calling
`request.enforcePinnedPublicKey(...)` sets the SDK's additional TLS public-key
validation, using its cURL `sha256//` pin syntax. Mutation is callback-scoped and
renderer-thread-only; copied metadata can be retained afterward. Java callback
errors deny the request and cross the native boundary. File/data URLs and
synchronous XMLHttpRequests bypass this SDK listener.

NetworkListener is unavailable in the bundled Free SDK. Installing a non-null
listener throws `UnsupportedOperationException`; removing a listener is allowed
and the getter returns null. The native adapter compiles against the SDK's
NetworkRequest interface, but live interception and TLS pin enforcement require
an edition above Free and have not been runtime-tested here.

The existing JNI DOM fixture runs local HTTP downloads and checks every download
callback, copied binary bytes, IDs above INT32_MAX, metadata, denial, cancellation,
callback replacement/errors, invalid IDs, recovery and View close from a
callback. It also verifies the Free edition's network-listener rejection.
