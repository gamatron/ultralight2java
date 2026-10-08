# SDK 2 Profiler

`UltralightProfiler` exposes all eight SDK profiling callbacks: begin/end scope,
begin/end frame, instant event, signed counter, and begin/end async event.
Install a Java implementation with `UltralightPlatform.setProfiler` before the
first renderer is created. The platform retains it until environment shutdown.
`profiler()` returns the Java delegate; `setProfiler(null)` removes it before
renderer creation.

Every callback may run concurrently on native SDK threads. Implementations must
be thread-safe and maintain scope stacks per thread. Names and optional details
are copied to Java strings; a missing detail remains null. Frame and async-event
IDs are unsigned 64-bit bit patterns stored in longs. Counters are signed longs.
A nonzero `beginEvent` result identifies a span; zero is the SDK's no-event
sentinel. Native callback failures do not unwind into the SDK: the first failure
is forwarded at the next JNI boundary, and a failed beginEvent returns zero.

The native adapter caches all Java method IDs while it is installed on the Java
owner thread. Native worker callbacks use these cached methods instead of
looking up application classes through a worker's class loader. Its global
reference points to a bridge with a weak delegate; the Java platform holds the
strong delegate, avoiding a native-rooted Java platform/delegate cycle.

Profiler callbacks must not re-enter renderer/lifecycle operations. The callback
scope explicitly rejects renderer/environment destruction and profiler service
replacement, and unwinds in finally on exceptions. The native profiler cannot
be removed/replaced after renderer creation. Close the environment to release
the renderer before the profiler; closing the internal JNI platform separately
while its profiler is installed is rejected after renderer creation.

Deterministic native cleanup temporarily retains Java callback delegates before
invalidating wrappers, through completion of native teardown. This keeps the
profiler reachable for final renderer-destruction callbacks even after its Java
platform field has been cleared. Platform cleanup clears the SDK profiler
pointer and destroys its adapter after renderer cleanup.

The SDK's built-in Perfetto writer is also available:

```java
// After activating/configuring the environment, before creating its renderer:
UltralightPlatform.instance().setPerfettoProfiler("run.perfetto-trace");
```

`perfettoProfilerPath()` reports the installed path; `profiler()` is null for
this native backend. Installing a Java delegate replaces a previously selected
Perfetto backend, and vice versa, before renderer creation. Native ownership
uses CreateProfilerPerfetto/DestroyProfilerPerfetto and keeps the writer alive
until platform teardown. Empty/null/embedded-NUL paths are rejected. If the
SDK factory reports the writer unavailable, installation throws without
replacing the old backend. Inspect the resulting file with Perfetto after
closing the environment so the writer has finished flushing.

Both backends require a Pro SDK with PROFILER enabled. The bundled Free SDK
explicitly rejects non-null Java/Perfetto installation; null removal is accepted
and both getters remain null. No fake installed profiler or trace file is
reported.

Verification: build/sdk2-profiler-test.log passes all JNI tests, including Free
feature rejection before and after renderer creation, plus a Java adapter
harness that exercises all eight callbacks concurrently on two threads. It
checks Unicode/null metadata, signed and unsigned bit patterns, balanced
per-thread stacks, async IDs, original exceptions and lifecycle guards.
This harness does not claim delivery from an actual native Pro renderer.
build/sdk2-profiler-pro-syntax.log compiles the complete conditional adapter,
SDK Perfetto factory/deleter and Platform.cpp plumbing with a temporary
feature-enabled forced include and unchanged vendor headers. It proves syntax,
not Pro library linking, native worker delivery or Perfetto file output; those
still require a feature-enabled Pro SDK.
