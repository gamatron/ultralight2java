# SDK 2 AudioOutput

`UltralightAudioOutput` exposes all nine SDK audio callbacks. Install it with
`UltralightPlatform.setAudioOutput` before creating the first renderer. The
platform retains the Java backend; `audioOutput()` returns the installed Java
delegate. Null removal is allowed before renderer creation. The backend must
remain installed/alive until the renderer is destroyed; close the environment
for deterministic renderer-then-platform cleanup.

Stream IDs, frame counts, channel counts and sample rates use Java longs for
SDK uint32 values. `UlAudioFormat` validates positive uint32 format values.
`createStream` receives this copied record. Native `pushSamples` copies
`numFrames * channels` interleaved 32-bit floats to a new Java array. Java code
can keep that array after the callback; no SDK sample pointer escapes to Java.
JNI array capacity and null sample buffers are checked before copying.

The remaining callbacks carry volume, paused state, flush/stop/destroy and an
optional playback clock. `getPlaybackPosition` returns frames actually played,
not frames submitted/buffered; reset it on flush and hold it while paused. It
uses a long unsigned-64-bit bit pattern. The default is zero (SDK wall-clock
fallback). Preferred output format defaults to stereo at 48000 Hz; overriding
it returns a validated `UlAudioFormat`. A null/exceptional preferred-format
callback transfers the error to the JNI boundary and supplies the valid SDK
default format, rather than a zero-channel/rate result.

Callbacks may run concurrently on native SDK threads. Implementations must
protect their own per-stream state. In particular, a full buffer must apply
backpressure: a waiting push must promptly return without writing its samples
when flush or stop is received. Flush preserves paused state; stop does not
destroy the stream, and a later flush can restart it. SDK destruction happens
after stop and after all pushes for that stream have finished.

The native adapter caches Java method IDs at installation and only locks its
stream-channel metadata map briefly. It holds no map lock or global Java
monitor during callbacks, so flush/stop can reach a backend with a waiting push.
Destroy clears native metadata, even if the Java callback fails. Backend
exceptions never unwind into SDK code; the existing callback-error boundary
preserves the original failure for the next JNI boundary.

The native-owned Java bridge holds a weak delegate. The Java platform retains
the backend normally, and deterministic native cleanup keeps callback delegates
strongly reachable through native teardown after Java wrapper invalidation.
This preserves final stop/destroy callbacks. Renderer/environment destruction
and callback-service replacement are blocked inside callbacks. The internal
JNI platform cannot be individually closed after renderer creation while its
AudioOutput is installed; environment shutdown preserves the required order.

This API requires a Pro SDK with MEDIA enabled. The bundled Free SDK explicitly
rejects non-null installation, accepts null removal and reports no installed
Java delegate. Renderer::Create without an audio backend is silent even with
media support; this binding does not supply an audio-device implementation.

Verification: build/sdk2-audio-test.log passes all six JNI tests, including
Free feature rejection before/after renderer creation, format bounds and a
Java adapter harness exercising all nine callbacks. The harness verifies full
uint32 stream IDs, 64-bit playback counts, format/sample metadata, default and
custom preferred format, retained Java sample arrays, original exceptions,
lifecycle guards and concurrent waiting pushes released by both flush and stop.
It verifies bridge concurrency/forwarding, not delivery/copying from actual
SDK-decoded PCM. build/sdk2-audio-pro-syntax.log compiles the feature-enabled
native adapter and Platform.cpp with MEDIA and PROFILER enabled together via a
temporary forced include and unchanged vendor headers. Pro linking, native
sample delivery, media decoding, hardware playback and audio/video sync remain
unverified without a matching Pro SDK and audio backend.
