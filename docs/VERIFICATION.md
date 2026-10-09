# Verification — 2026-10-09

Bundled SDK: 2.0.0-beta.2 Free, Windows x64/Linux x64/macOS arm64. Download archive SHA-256 values are recorded in sdk/DOWNLOADS.json. Runtime reports 2.0.0, while CMake pins the beta package version.

Verified locally on Windows x64, MSVC 14.43, Temurin 21 build / Temurin 25.0.4.7 runtime, real NVIDIA desktop OpenGL 4.1.

| Check | Result |
| --- | --- |
| Full Gradle build, JNI linking, Java/Javadoc, JNI tests | PASS |
| CPU and GPU GLFW smoke tests with -Xcheck:jni | PASS |
| Framebuffer glyph ink/background oracle | PASS |
| Throwing GPU callback, driver replacement and cleanup | PASS |
| JavaScript custom-class example and finalization | PASS |
| Offline PNG example with native DOM mutation | PASS; log/sdk2-dom.png visually inspected |
| JavaScript-disabled DOM, Unicode, selectors/errors, events and navigation | PASS |
| Borrowed event expiry and renderer-thread checks | PASS |
| DOM geometry/styles and mixed node/text mutations | PASS |
| DOM colors/style values, validity, range rectangles/comparison, enum metadata | PASS |
| Model change callbacks, formatter Unicode, callback lookup/removal and exception transfer | PASS |
| Staging/published tables, alias lifetime, stable snapshot, list-row expiry | PASS |
| Action payload bool/int64/double/string, Unicode/NUL, callback binding ownership | PASS |
| HTML list row action/source with JavaScript disabled | PASS |
| Thread-safe contexts, 3-worker model updates, owner-turn errors, opposite foreign binding calls | PASS |
| Published acquisition after native View collector detachment | PASS |
| Trigger injection allow/deny, origin-rule override, callback replacement/error | PASS |
| Native Editor copy/paste: Unicode, HTML, source URL, binary payload input | PASS |
| Editor composition, geometry, selection and listener lifecycle | PASS; background-fill limitation in docs/EDITOR.md |
| Renderer task FIFO/delay, worker posting, exception transfer and close | PASS |
| Gamepad connection events, axis/button values and page polling | PASS |
| JS binary copies/shared direct buffers, all typed-array types, detach/navigation | PASS |
| JSRuntime context tasks, workers/errors/teardown, weak collection and dead-context callbacks | PASS |
| JSAPI namespaces/constants/functions/JSON events and promise settlement/lifetimes | PASS |
| JSAPI worker-posted binary events, per-page factories and consumed values | PASS |
| JSAPI injection allow/deny, origin override, iframe, removal and Java failures | PASS |
| SDK JSClass construction, methods/properties, borrowed handles and script/Java errors | PASS |
| Class holder/adoption/detach, GC, protection through navigation and renderer teardown | PASS |
| HTTP download callbacks/data, denial, cancellation, replacement/errors and close | PASS |
| NetworkListener Free-edition rejection | PASS; paid-edition interception NOT RUN |
| SDK CSS color parsing/state, alpha, wide-gamut conversion and hex serialization | PASS |
| New RG8/RGBA16F/RGBA16UI/RGBA32F bitmap formats | PASS |
| Custom padded-row CPU surface, scroll both directions, padding intact | PASS |
| Linux x64 native build/link/install, GCC 13.3 / SDK 2 | PASS; Linux JVM runtime tests NOT RUN |
| macOS arm64 native build and runtime | NOT RUN locally |
| CI workflow after migration | NOT RUN remotely |

Logs are in build/sdk2-final-checks.log, build/sdk2-dom-clipboard.log and build/sdk2-verification.log. Screenshots are in log/. Generated logs/images are not committed. The current 504 generated DOM/JavaScript methods on 26 handle types cover CAPI_DOM*.h, CAPI_JSValue.h, CAPI_JSBuffer.h, CAPI_JSRuntime.h, CAPI_JSAPI.h and CAPI_JSClass.h, with managed destruction/cleanup and handwritten View factories. This does not cover every SDK family; docs/DOM_BINDING_COVERAGE.txt records outstanding adapters within its stated scope. DOM–JavaScript interop, binary buffers and renderer task scheduling are implemented. Download/Network listener adapters are implemented; remaining platform services are migration work. Basic model synchronization, nested record lifetime and post-sync task ordering passed in build/sdk2-data-final.log. Output-structure adapters passed in build/sdk2-values-test.log; model change/format callbacks passed in build/sdk2-format-test.log. Tables passed in build/sdk2-tables-test.log, action payloads in build/sdk2-actions-test.log, and HTML row actions in build/sdk2-row-actions-test.log. Thread-safe context/concurrency checks passed in build/sdk2-dom-concurrency-final.log; injection checks passed in build/sdk2-injection-test.log. The updated JavaScript-disabled PNG example passed in build/sdk2-data-png.log; log/sdk2-dom-data.png was visually inspected. The installed GPU distribution also passed from another working directory (build/sdk2-distribution-run.log).

Full build, all 6 JNI tests, CPU/GPU GLFW smoke, GPU failure cleanup, JavaScript example and offline PNG passed again after the concurrency/injection changes (build/sdk2-threaded-final-examples.log). GPU smoke issued 1224 draw calls and released its resources. This is Windows evidence; Linux/macOS runtime remains unverified locally.

Reproduce the full build and GUI checks:

```powershell
./scripts/build.ps1 build ':examples:ultralight-java-example-glfw:smokeTest' ':examples:ultralight-java-example-glfw:gpuSmokeTest' ':examples:ultralight-java-example-glfw:gpuFailureTest' ':examples:ultralight-java-example-javascript:run'
./scripts/build.ps1 ':examples:ultralight-java-example-png:run' '--args=--offline C:/output/dom.png'
```

SDK 2 owning page JavaScript handles, DOM conversions, arrays/object properties, function calls, copied script errors, Unicode/NUL, cross-page rejection and navigation lifetime passed in build/sdk2-js-final-examples.log. All 6 JNI tests, full build, the existing standalone JavaScript example, the new pageScriptExample, CPU/GPU smoke and GPU failure cleanup passed. GPU smoke issued 1214 draw calls and released resources. Offline PNG passed in build/sdk2-js-png.log; log/sdk2-js-dom.png was visually inspected.

CAPI_JSValue.h callback/bulk-output adapters are implemented: property batches, capacity-limited own entries, copied error details, UTF-8 attempts, native Java functions, borrowed callback expiry/retention, nested script calls, Java exception transfer, thrown script values and synchronous raw JavaScriptCore access. These passed in build/sdk2-js-complete-checks.log together with the full build, all 6 JNI tests, both JavaScript examples, CPU/GPU smoke and GPU failure cleanup. GPU smoke issued 1222 draw calls and released resources. SDK-generated value/error/property constants, read-only property behavior and typed-array/buffer lengths passed in build/sdk2-js-enums-test.log.

Final build, all 6 JNI tests and the SDK 2 page-script example passed after enum generation/documentation updates (build/sdk2-js-final-build.log). Generated DOM/JSValue coverage reports 443 methods on 21 handle types and no pending declarations within those headers. Other SDK API families listed above remain incomplete.

Editor API and all three EditorListener notifications are bound and verified. Real input tests cover styled Unicode/emoji composition, UTF-16 selection/marked offsets, copied caret/character/composition rectangles, finish/cancel/commit, surrounding text, readonly/focus/inputmode/enterkeyhint states, listener replacement during callbacks and exception transfer. The first character's red underline is checked in the CPU framebuffer. Full build, all 6 JNI tests, both JavaScript examples, CPU/GPU smoke and GPU failure cleanup passed in build/sdk2-editor-verified.log. See docs/EDITOR.md for the observed beta-SDK background-fill limitation, reproduced by a direct C++ color control. The normal composition PNG was visually inspected.

Offline PNG also passed after Editor changes (build/sdk2-editor-png.log); log/sdk2-editor-dom.png was visually inspected. Latest GPU smoke issued 1245 draw calls and released resources. Linux/macOS runtime verification remains unavailable locally.

Renderer task posting and delayed posting passed DOMTest in
build/sdk2-renderer-tasks-lifetime-test.log: worker posting, FIFO, nested tasks,
minimum delay, owner-thread execution, callback exceptions, posting while an
earlier task exception is pending, close racing with posting, cancellation on
close and release of captured Java objects. Only the posting JNI boundary skips
consuming pending callback failures; this is not a general change to callback
exception routing across every concurrent SDK API.

Gamepad events and SDK 2 JavaScript binary buffers passed DOMTest in
build/sdk2-jsbuffer-test.log. Gamepad connection/disconnection events, Unicode
device ID, axis values and analog button states were observed in the real page.
Binary tests cover all 11 typed-array element types, copy and shared direct-buffer
factories, remaining-range offsets, bidirectional Java/page mutation, snapshots,
native byte-access pinning, detachment, invalid ranges/types/input buffers,
cross-page rejection and navigation lifetime. The full build, all 6 JNI tests,
CPU/GPU GLFW smoke, GPU failure cleanup and both JavaScript example modes passed
in build/sdk2-renderer-buffer-verified.log. The page example now demonstrates
shared bytes and snapshot output. GPU smoke issued 1246 draw calls in 107 command
lists and released resources.

Offline PNG passed in build/sdk2-renderer-buffer-png.log and
log/sdk2-renderer-buffer-dom.png was visually inspected. Authored diff checks pass;
runtime-generated tracked example logs were backed up under build/ and restored.

The JSRuntime binding covers all declarations in CAPI_JSRuntime.h, including
managed weak-reference destruction. A synchronous JavaScriptCore collection
helper also uses ulJSContextGetJSContextRef without exporting its address.
DOMTest passed in build/sdk2-jsruntime-teardown-test.log. Evidence covers worker
context posting, FIFO/nested tasks, borrowed-context expiry/retention, tasks
outliving their posting handle, destruction callbacks on navigation, skipped
tasks after page/View destruction, copied handle counts, weak locking, actual
JavaScript object collection, collected-callback expiry, replacement releasing
captured Java objects, native worker computation, page-thread rejection on
workers, completion after navigation, work/completion exceptions and completion
of already running work during renderer shutdown. An asynchronous navigation
may execute an earlier task before destroying its context; this is explicitly
tested rather than treated as cancellation at loadHTML().

Full build, all 6 JNI tests, both JavaScript modes, CPU/GPU GLFW smoke and GPU
failure cleanup also passed after JSRuntime integration in
build/sdk2-jsruntime-verified.log. GPU smoke issued 1238 draw calls in 106 command
lists and released its resources. This remains Windows runtime evidence.

Offline PNG passed in build/sdk2-jsruntime-png.log; log/sdk2-jsruntime-dom.png
was visually inspected. Runtime example logs were backed up under build/ and
restored, and the authored diff check passes.

Initial JSAPI namespaces and promises passed DOMTest and the updated page-script
example in build/sdk2-jsapi-diagnostics-test.log. Evidence covers nested namespace
injection, numbers/booleans/Unicode/structured constants, frozen nested objects,
borrowed function arguments, copied schema, metadata/diagnostics, JSON events,
detach/reattach, owning and non-owning aliases, last-owner ULJS_DETACHED errors,
promise resolve/reject, asynchronous settlement observation, callback expiry,
worker completion followed by worker close, consumed result ownership, script
rejection values, vanished pages, rejection on abandoned resolvers and Java
completion exceptions. Diagnostics API roots/levels were observed in page script.
Five JSAPI callback/class adapters remain listed in DOM_BINDING_COVERAGE.txt.

Full build, all 6 JNI tests, CPU/GPU GLFW smoke, GPU failure cleanup and both
JavaScript modes passed in build/sdk2-jsapi-verified.log, including rejection of
subsequent settlement attempts. GPU smoke issued 1210 draw calls in 104 command
lists and released resources. Offline PNG passed in build/sdk2-jsapi-png.log;
log/sdk2-jsapi-dom.png was visually inspected. Authored diff checks pass and
generated tracked example logs were backed up under build/ and restored.

Async registration and property callbacks passed DOMTest in
build/sdk2-jsapi-property-test.log. Evidence covers borrowed async-call expiry,
owning resolver handoff to a Java worker, completion/close on that worker,
Java callback failure rejecting the promise without leaving an open resolver,
DomJSThrow consuming a script rejection value, explicit abandonment, API-owner
detachment observed from a worker and later successful settlement. Property
tests check live reads/writes, consumed getter values, expired assigned-value
handles, false setter results, readonly behavior in strict/non-strict script,
script getter/setter exceptions and the original Java getter/setter failures.
The older View.evaluateScript() path now rethrows a queued Java callback failure
before constructing an SDK fallback script exception. The page-script example
also exercises a readonly native property and an async sum on an SDK worker.
JSClass registration is implemented in the subsequent class verification below.

Full build, all 6 JNI tests, both JavaScript modes, CPU/GPU GLFW smoke and GPU
failure cleanup passed in build/sdk2-jsapi-async-property-verified.log. GPU smoke
issued 1201 draw calls in 103 command lists and released resources. Offline PNG
passed in build/sdk2-jsapi-async-property-png.log; its output has the same SHA-256
as the previously visually inspected sdk2-jsapi-dom.png. Runtime example logs
were backed up under build/ and restored; the authored diff check passes.

JSAPI per-page event arguments and injection filters passed in
build/sdk2-jsapi-injection-test.log. Tests cover worker posting, independent
page contexts, consumed string/binary handles, undefined arguments, argument
overflow cleanup and factory failures. Injection checks cover default-policy
denial, callback replacement, expired borrowed API handles, explicit-rule
override for opaque main/subframes, filter removal and recovery after Java
failure. Context creation can be deferred until first script evaluation.

Full build, all JNI tests, both JavaScript modes, CPU/GPU smoke and GPU failure
cleanup passed again in build/sdk2-jsapi-event-injection-verified.log. GPU smoke
issued 1230 draw calls in 105 command lists and released resources. The generated
coverage at that checkpoint had 490 methods on 24 handle types. JSClass coverage
has since been added; remaining platform families are outside this report.
Offline PNG passed in build/sdk2-jsapi-event-injection-png.log; its output matches
the previously visually inspected PNG by SHA-256. Example runtime logs were
backed up under build/ and restored; the authored diff check passes.

SDK JSClass adapters passed in build/sdk2-jsclass-failures-test.log and
build/sdk2-jsclass-lifetime-test.log. They cover Unicode class/method results,
constructor failure/null/script exceptions, method/getter/setter Java and script
exceptions, consumed return values and expired callback arguments, readonly and
rejected assignments, frozen definitions, identical repeated wrappers,
holder ownership refusal and non-owning-to-owning upgrade, detach/state queries,
external memory hints and deferred holder/destructor cleanup. Actual GC is
confirmed by a weak-reference callback before deferred holder release. Two
protections keep an adopted instance alive through navigation. Protected holder
detach waits for the last token. A token surviving renderer teardown releases
its holder on a worker closing that token.

Full build, all 6 JNI tests, both JavaScript modes, CPU/GPU smoke and GPU failure
cleanup passed in build/sdk2-jsclass-verified.log. The page example now constructs
and calls an SDK-native Counter and checks its holder cleanup on navigation.
GPU smoke issued 1229 draw calls in 105 command lists and released resources.
The coverage report includes all CAPI_JSClass declarations, with 504 generated
methods on 26 handle types and no outstanding declarations in its stated scope.
This does not cover the remaining platform families or prove Linux/macOS
runtime behavior.
Offline PNG passed in build/sdk2-jsclass-png.log; its SHA-256 still matches the
previously visually inspected output. Generated runtime logs were backed up
under build/ and restored, and the authored diff check passes.

Download/Network listener adapters passed in build/sdk2-downloads-test.log and
build/sdk2-downloads-lifetime-test.log. Local HTTP fixtures verify all six
download callbacks, uint32 IDs above INT32_MAX, expected size/name/URL, complete
binary chunks retained after callback return, denied requests, cancellation
with no later data, replacement inside Begin, original request exceptions and
recovery, invalid returned IDs and View close inside Begin. NetworkListener's
Free-edition rejection/removal is verified. Its native request/decision adapter
compiles, but paid-edition interception and TLS pin enforcement were not run.

Full build, all 6 JNI tests, both JavaScript modes, CPU/GPU smoke and GPU failure
cleanup passed in build/sdk2-transfer-listeners-verified.log. GPU smoke issued
1220 draw calls in 104 command lists and released resources. Offline PNG passed
in build/sdk2-transfer-listeners-png.log, with SHA-256 matching the previously
visually inspected output. Runtime logs were backed up under build/ and restored;
the authored diff check passes. See docs/DOWNLOADS_NETWORK.md for lifecycle and
edition contracts. Remaining new services include URL, AudioOutput,
Profiler, ThreadFactory and GCListener; ImageSource also lacks a Java adapter.

Both CAPI_Color exports and its inline RGBA constructor are exposed through
DomColor and UltralightPlatform. build/sdk2-color-helpers-test.log verifies
named/modern rgb/hsl/display-p3 input, sRGB output, transparent vs unset,
invalid/null input, embedded-NUL rejection, alpha hex and 8-bit quantization
round trips. The page JavaScript example also exercises SDK CSS color parsing
and serialization.

Full build, all 6 JNI tests, both JavaScript modes, CPU/GPU smoke and GPU failure
cleanup passed after the color helpers in build/sdk2-color-transfer-verified.log.
GPU smoke issued 1230 draw calls in 104 command lists and released resources.
Offline PNG passed in build/sdk2-color-transfer-png.log, with SHA-256 matching
the previously visually inspected output. Runtime logs were backed up under
build/ and restored; the authored diff check passes.

URL binding coverage is now 35/35 CAPI_URL exports. The owning UltralightURL API
and page JavaScript example cover parsing, components, relative resolution,
query parameters and encoding, file paths, copying and destruction. See
URL.md for ownership, canonicalization, default ports and the beta SDK's
trailing-NUL string-container limitation. build/sdk2-url-test.log passes the complete existing
DOM/JS fixture with URL assertions; sdk2-url-nul-native-probe.log independently verifies SDK string containers
strip a trailing NUL while preserving embedded NUL followed by text.

Full build, all JNI tests, both JavaScript modes, CPU/GPU smoke and GPU failure
cleanup passed in build/sdk2-url-verified.log. The URL example publishes a
resolved Unicode query through JSAPI. GPU smoke issued 1230 draw calls in 103
command lists and released resources. Both the online PNG example and a
separate deterministic offline run passed (build/sdk2-url-png.log); offline
SHA-256 matches the previously visually inspected output. Runtime logs were
backed up under build/ and restored.

Remaining service adapters: AudioOutput, Profiler, ThreadFactory and ImageSource. Paid-only runtime paths and Linux/macOS build/runtime remain
unverified locally.


GCListener now has a typed Java listener/snapshot API, setter/getter/status,
conditional native adapter and deterministic renderer cleanup. With the Free
SDK, non-null installation and status explicitly throw UnsupportedOperationException;
null removal leaves no installed listener. build/sdk2-gc-listener-test.log and
build/sdk2-url-gc-test.log pass all JNI tests, including the Java callback harness
for all three callbacks, collection decisions, copied heap data/modes, unsigned
byte-count bit patterns, original exceptions and lifecycle guards. Closing the
renderer/environment or replacing/removing the GC listener inside a callback is
rejected before lifecycle state changes; the environment remains usable after
callback errors.

build/sdk2-gc-listener-pro-syntax.log checks the complete conditional C++ adapter
and Renderer.cpp against SDK declarations with a temporary feature-enabled
forced include. This is compile proof only; no Pro library linking or live GC
notifications/pressure/collection-timing behavior was verified. See GC_LISTENER.md.

The final full build, all 6 JNI tests, both JavaScript modes, CPU/GPU smoke and
GPU failure cleanup passed in build/sdk2-url-gc-verified.log. GPU smoke issued
1223 draw calls in 103 command lists and released resources. The deterministic
PNG example passed in build/sdk2-url-gc-png.log and its SHA-256 matches the
previously visually inspected output. Runtime logs were backed up under build/
and restored; the authored diff check passes.

Remaining service adapters are AudioOutput, Profiler, ThreadFactory and
ImageSource. Linux/macOS builds/runtime and paid-edition runtime paths still
need their matching environments.

Profiler now exposes all eight callbacks plus platform installation/getters and
the SDK Perfetto factory/deleter. Native worker callbacks use method IDs cached
at installation and copied Java strings. The platform retains delegates for the
entire environment; deterministic collector cleanup holds required delegates
through native teardown after Java invalidation. Profiler service replacement
and renderer/environment destruction are rejected inside protected callbacks.
SDK profiler ownership survives until renderer cleanup; its SDK pointer is then
cleared before adapter/writer destruction. See PROFILER.md for API contracts.

build/sdk2-profiler-test.log passes all 6 JNI tests. The profiler coverage checks
Free SDK rejection before/after renderer creation and all eight Java adapter
callbacks concurrently on two threads, including Unicode/null metadata,
signed counters/unsigned ID bit patterns, per-thread scope balance, async spans,
original exceptions and lifecycle guards. This is a Java callback harness,
not a claim that the Free renderer delivers native Pro profiling notifications.
build/sdk2-profiler-pro-syntax.log compiles the complete feature-enabled native
adapter, SDK Perfetto factories and Platform.cpp without changing vendor headers.
Pro linking/native worker notifications/Perfetto file output remain unverified.

Full build, all 6 JNI tests, both JavaScript modes, CPU/GPU smoke and GPU failure
cleanup passed in build/sdk2-profiler-verified.log. GPU smoke issued 1243 draw
calls in 107 command lists and released resources. The deterministic offline PNG
example passed in build/sdk2-profiler-png.log, with SHA-256 matching the previously
visually inspected output. Runtime logs were backed up under build/ and restored;
the authored diff check passes.

Remaining adapters: AudioOutput, ThreadFactory and ImageSource. Linux/macOS
build/runtime and paid-edition runtime paths still need matching environments.

AudioOutput now exposes all nine callbacks, copied/validated format records,
platform installation/getter and native ownership. Samples are copied into
Java float arrays; only channel metadata is locked, with no lock spanning Java
callbacks. Cached method IDs avoid worker application-class lookup. Delegate
retention through native cleanup also covers audio stop/destroy callbacks;
platform teardown clears/destroys audio after renderer cleanup. See AUDIO_OUTPUT.md.

build/sdk2-audio-test.log passes all 6 JNI tests. The new coverage checks Free
feature rejection before/after renderer creation, uint32 format bounds and a
Java adapter harness for every callback, full uint32 stream IDs, 64-bit playback
counts, sample/format forwarding, defaults, original exceptions and lifecycle
guards. Waiting push calls are concurrently released by both flush and stop,
with paused state and retained Java sample arrays preserved. This is Java bridge
proof; actual SDK PCM delivery/copying, decoding, hardware playback and A/V sync
need a MEDIA-enabled Pro SDK and audio backend.

build/sdk2-audio-pro-syntax.log compiles the complete conditional audio adapter
and Platform.cpp with MEDIA and PROFILER enabled together, using a temporary
forced include without vendor-header edits. Pro library linking/runtime is not
proved by this syntax check.

Full build, all 6 JNI tests, both JavaScript modes, CPU/GPU smoke and GPU failure
cleanup passed in build/sdk2-audio-verified.log. GPU smoke issued 1233 draw calls
in 107 command lists and released resources. Offline PNG passed in
build/sdk2-audio-png.log; its SHA-256 matches the previously visually inspected
output. Runtime logs were backed up under build/ and restored; the authored
diff check passes.

Remaining adapters: ThreadFactory and ImageSource. Linux/macOS build/runtime
and paid-edition runtime paths still need matching environments.

ThreadFactory now exposes all seven SDK thread types, nullable copied names,
scoped one-shot requests and SDK-owned native ID/handle results. Actual Windows
threads use _beginthreadex; POSIX uses joinable pthread_create with pointer/
integer pthread_t conversion. Native method IDs are cached at installation,
callback scopes expire deterministically and post-start Java failures preserve
successful SDK creation/entry-data ownership. Platform/renderer shutdown keeps
factory delegates reachable until native cleanup. See THREAD_FACTORY.md.

build/sdk2-thread-factory-test.log passes the complete DOM/JS fixture with an
actual SDK-installed factory. It checks metadata, late replacement rejection,
foreign-thread and duplicate-start rejection, scope expiry and a Web Worker
that returns 42 after its Java factory throws immediately after native start.
The original exception reaches JNI unchanged. build/sdk2-native-thread-probe.log
independently verifies Windows ID/HANDLE correspondence, join, Unicode naming,
exactly-once entry execution and post-start ownership. The page JavaScript
example creates four SDK threads through the factory and gets worker=42.

Full build, all 6 JNI tests, both JavaScript modes, CPU/GPU smoke and GPU failure
cleanup passed in build/sdk2-thread-factory-verified.log. GPU smoke issued 1246
draw calls in 106 command lists and released resources. Offline PNG passed in
build/sdk2-thread-factory-png.log; SHA-256 matches the previously visually
inspected output. Runtime logs were backed up under build/ and restored;
the authored diff check passes. build/sdk2-thread-factory-pro-syntax.log also
checks combined MEDIA/PROFILER platform service declarations (syntax only).

Remaining adapter: ImageSource. Linux/macOS native build/runtime and paid-edition
runtime paths remain unverified. Local WSL Ubuntu 24.04/Temurin 25 is available,
but currently has no gcc/g++/clang/cmake toolchain.


## ImageSource migration (Windows, SDK 2.0.0-beta.2)

All 12 CAPI_ImageSource.h operations are mapped to typed C++ RefPtr bindings.
See IMAGE_SOURCE.md and IMAGE_SOURCE_BINDING_COVERAGE.txt for lifetime contracts
and scoped coverage. The existing DOM fixture validates CPU pixel invalidation,
texture-backed CPU fallback, replacement through a new image URL, registration
and bitmap ownership, Unicode provider lookup, navigation and thread rejection.
The previously missing Bitmap.nativeUnlockPixels JNI implementation is repaired.

The direct SDK-only probe reproduces the UTF-8 imgsrc identifier decoding failure
and retained decoded images after registry replacement; ASCII assets (with or
without an ending newline) work. Log: build/sdk2-image-source-native-probe.log.

The focused DOM test passed in build/sdk2-image-source-test.log. The final build,
all 6 JNI tests, original JavaScript and updated page-script examples, offline
PNG, CPU/GPU smoke and GPU failure example passed in
build/sdk2-image-source-verified.log. The page-script example verifies actual
ImageSource framebuffer changes. GPU smoke submitted 1223 draw calls in 104
command lists and released resources. ImageSource external GPU texture sampling
itself was not exercised by the CPU framebuffer test.

Linux/macOS native builds/runtime and paid-only SDK runtime paths remain
unverified. C++-only ImageSource/provider listener interfaces are outside the
12-export C API adapter scope.


## Linux native build and raw JavaScriptCore BigInt

The Linux x64 JNI library compiled, linked and installed successfully in Ubuntu
24.04 WSL2 with GCC 13.3, CMake 3.28.3 and Temurin 25 JNI headers. The SDK pin is
2.0.0-beta.2. All project compiler warnings remain errors. Output and SDK runtime
libraries/resources are installed into build/linux-prefix; Windows output stays
in its original Gradle native directory. Evidence:
build/sdk2-linux-native-build.log and build/linux-prefix/lib/libultralight-java.so.

The compiler/sysroot/CMake were downloaded as Ubuntu packages and extracted only
under .tools/linux-sdk2-toolchain, without a system package installation. The
local build script is .tools/linux-sdk2-toolchain/build.sh. Its separate CMake
output is build/linux-cmake. Linux SDK shared-library dependencies were inspected
with ldd; this does not prove a JVM runtime test.

GCC revealed ambiguous single-line conditions in the DOM/JS and download callback
adapters. Explicit braces repair the diagnostics while retaining unconditional
JNI exception checks. The generated byte-array adapter was corrected in
scripts/js_adapters.py and regenerated (504 methods, 26 types, 0 outstanding
scoped declarations).

The old JavaScriptCore JSType mappings also omitted kJSTypeBigInt. BIG_INT is now
mapped both for value type queries and class conversion callbacks. The existing
JSContextLockTest verifies the type and exact decimal serialization of
123456789012345678901234567890n. Windows MSVC build and this focused test passed
in build/sdk2-raw-jsc-bigint-test.log. The launcher also now checks bin/javac on
Unix and follows Java symlinks when locating the JDK; the Unix PowerShell launcher
itself has not been run in WSL.

At the user's requested shutdown boundary, Linux JVM tests/examples have not
started. No build/test/download process remains running. The broader SDK audit
identified follow-up bitmap helpers (native format metadata, is_compressed,
MaxDimension and EncodePNG) and font-file face-index support; those have not yet
been implemented in this phase. See SDK2_REMAINING.md.


## Bitmap helpers and shutdown checkpoint (2026-10-08)

Native format metadata, compression queries, maximum dimensions, guarded bitmap
allocation and owning EncodePNG buffers are implemented. DOMTest uses ImageIO as
an independent PNG/pixel oracle for channel conversion, unpremultiplication and
buffer lifetime. All 6 Windows JNI tests passed (build/sdk2-bitmap-verified.log).
The updated PNG example passed and retained its previous output SHA256
(build/sdk2-bitmap-example-build.log). Linux compile/link/install passed
(build/sdk2-bitmap-linux-build.log).

Linux JSContextLockTest passed with exact BigInt serialization. The filesystem
fixture loads real external CSS on a daemon SDK worker, but the deliberate Java
IllegalStateException in OpenFile is not observed by renderer.update(). This is
an unresolved Linux failure, recorded in build/sdk2-callback-diagnostic2-runtime.log.
The harness stopped before Linux DOM/pixel-buffer fixtures. Temporary diagnostic
prints were removed from source; installed Linux diagnostics require a rebuild.
No new build or test was started after the user's final shutdown request.
See SDK2_REMAINING.md for the resume point. No processes remain running.


## Linux worker exceptions, default surfaces and clean example shutdown (2026-10-09)

All 6 JNI tests passed on Windows and Linux. FilesystemWorkerTest proves external
CSS loading on a real daemon worker, exact original IllegalStateException transfer,
buffer release errors and actual BGRA pixels through the default SDK BitmapSurface.
The original Linux failure was recursive application-class resolution while a
class cache mutex was held. Exception classification now resolves its weak type
reference during JNI_OnLoad, where the initiating Java classloader is available.
FindClass errors no longer reenter classification; JNI unload explicitly deletes
the weak reference, without JNI calls from static destructors after JVM exit.

The existing Linux page-script example exposed a separate cross-runtime RTTI
traversal crash in View.surface(). The SDK binary contains libc++abi RTTI, while
JNI is built with GCC/libstdc++. Exact surface type checks preserve Java/native
surface recognition without dynamic_cast traversal across those implementations.

After that repair, page-script and PNG completed their functional assertions but
crashed after Java cleanup. Purging SDK caches before releasing the renderer on
its owner thread resolves both process-exit failures. The page-script checks now
cover ImageSource framebuffer changes, native DOM/page JS, shared arrays, namespaces,
classes/finalization, async properties and a native Web Worker returning 42. Both
custom and default thread factories showed the earlier failure; a direct SDK-only
C++ image/font/worker probe did not reproduce it, so this is integration evidence,
not a standalone SDK defect claim. Temporary example flags/traces were removed.

Final evidence: build/sdk2-linux-fixes-final-tests.log (Linux 6 tests),
build/sdk2-cache-drain-linux-examples.log (raw/page JavaScript and offline PNG,
clean exits), build/sdk2-linux-fixes-windows-verified.log (Windows 6 tests and
same examples), build/sdk2-linux-fixes-full-windows.log (full build, CPU/GPU smoke
and GPU failure cleanup). GPU smoke submitted 1194 draws in 102 command lists and
released resources. Linux PNG output differs from Windows because native fonts
are platform-specific; byte identity across platforms is not claimed.

macOS ARM, Linux GLFW GPU and paid-only runtime remain unverified. The following
sections record subsequent font and raw JavaScriptCore completion.


## FontFile and concurrent font-loader adapter

All 10 FontFile C API operations and all 3 FontLoader callbacks are mapped to
typed C++ RefPtr/Java adapters. Buffer inputs are snapshots; buffer getters own
references that survive FontFile closure. Index -1/default and explicit face
selection, Unicode paths, metadata/hash and closed-handle checks passed in the
existing DOM fixture. A custom in-memory font loader rendered actual glyph ink
using cambria.ttc face 1 on Windows and DejaVuSans.ttf face 0 on Linux. Its original
IllegalStateException reaches Java, and callback lifecycle protections are checked.
These are Free SDK runtime checks. SDK thread-safe loader callbacks cache method
IDs at installation and return immutable path/byte descriptions.

All 6 tests passed: build/sdk2-font-complete-windows-tests.log and
build/sdk2-font-complete-linux-tests.log. Linux native build/install:
build/sdk2-font-linux-build.log. FONTS.md documents source snapshots, native
ownership, loader lifetime and limitations; FONT_BINDING_COVERAGE.txt reports 0
pending declarations in this font family. The separate raw JavaScriptCore audit
is recorded below.


## Raw JavaScriptCore SDK 2 extensions (2026-10-09)

The 19 new JS_EXPORT declarations were explicitly audited. 17 have typed public
Java APIs for native functions with retained data, bulk properties, enumeration
windows, descriptors, freeze, typed errors/details, actual-function distinction,
Promise inspection, external memory hints and ArrayBuffer detachment. The 2
version-1000 class metadata helpers are used internally, without public Java
pointer setters. Raw Java JSClass uses the extended ABI; the pinned beta's
automatic-prototype static functions receive a legacy thunk. Page native classes
use the separate owning SDK API. See RAW_JAVASCRIPT_SDK2.md and
RAW_JAVASCRIPT_BINDING_COVERAGE.txt for the exact adaptation boundary.

JSContextLockTest now executes the raw additions on an actual page context and
proves Unicode, copied error/source details, callable Proxy distinctions,
all Promise states, detached byteLength, count-only and paged enumeration,
non-enumerable attributes, inherited-setter bypass, exact JS exception identity,
Unicode Java callback messages, partial writes and foreign-group rejection.
A weak-reference oracle proves script retains callback data after Java wrapper
closure and context-group destruction releases the native JNI reference.
Foreign-group thrown errors are converted into a local TypeError. JNI enum
attribute conversion now uses IsSameObject; class attributes use the correct
class-attribute converter rather than the property-attribute converter.

Windows full build/Javadocs/tests and raw/page examples passed:
build/sdk2-raw-full-windows.log. Six JNI tests plus the raw example passed after
the final foreign-exception guard: build/sdk2-raw-foreign-guard-windows.log.
CPU/GPU smoke, GPU failure cleanup and offline PNG passed:
build/sdk2-raw-final-windows-smoke.log. Fonts and all example modes had also passed
build/sdk2-font-full-windows-verified.log.

Strict Linux compile/link/install passed: build/sdk2-raw-linux-build.log.
Six JNI tests (including the callback lifetime oracle) passed:
build/sdk2-raw-final-linux-tests.log. Raw/page JavaScript and offline PNG passed
with clean exits: build/sdk2-raw-final-linux-examples.log. The final isolated guard
is checked again in build/sdk2-raw-foreign-guard-linux-build.log,
build/sdk2-raw-foreign-guard-linux-tests.log and
build/sdk2-raw-foreign-guard-linux-example.log.

macOS ARM build/runtime, Linux GLFW GPU and paid-only runtime remain unverified.
No commit or push was performed. Generated tracked example logs and PNG output
are backed up under build/ and restored to the baseline after execution.


## Extended raw class ABI and final verification (2026-10-09)

Raw classes now use version-1000 callbacks and internal JSClassGetPrivate /
JSClassSetPrivate metadata. Static methods, inherited global classes, direct
prototype calls, NO_AUTOMATIC_PROTOTYPE, Unicode names and saved functions after
Java class closure pass on Windows/Linux. Weak references prove callback release
at runtime close. Initialize/finalizer exceptions preserve original identity;
cleanup still permits activation of a fresh environment.

The pinned SDK beta.2 calls automatic-prototype static functions with the legacy
six-argument ABI instead of the Ex eight-argument ABI. A legacy thunk uses
SDK-created function identities; direct static functions keep their Ex ABI.
SDK-only probes reproduce this on Windows/Linux. A second SDK-only probe crashes
on Linux when raw JSC initialization precedes the first renderer. JNI now rejects
that process sequence with IllegalStateException; create the renderer first when
using both APIs. RAW_JAVASCRIPT_SDK2.md and docs/probes record both diagnostics.

Final Windows full build/Javadocs, seven JNI tests, CPU/GPU smoke, GPU failure
cleanup, raw JavaScript and offline PNG:
build/sdk2-class-full-windows-verified.log. The Linux-only eighth test is skipped
on Windows. Page/DOM/native-class/worker example:
build/sdk2-class-page-windows-verified.log.

Final Linux strict native build/install: build/sdk2-class-complete-linux-build.log.
All eight JNI tests: build/sdk2-class-complete-linux-tests.log.
Raw/page JavaScript and offline PNG: build/sdk2-class-complete-linux-examples.log.
macOS ARM native/runtime, Linux GLFW GPU and paid-only runtime remain unverified.
No commit or push was performed; generated tracked logs/images are restored after
backing up results under build/.
