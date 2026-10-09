# SDK callback threads

Ultralight may call the Java filesystem and logger from its native resource
workers, not just from the thread that owns the renderer. Implementations must
therefore be thread-safe. They must not call owner-thread-only Ultralight APIs
from those workers. Delegated buffer release can also happen on an SDK thread.

`JniEnv::from_thread()` attaches previously unattached workers as JVM daemon
threads. The attachment lasts for the native thread's lifetime and is detached
on thread exit. Existing JVM-owned threads are not detached. The VM pointer is
cleared on JNI library unload, and failed `GetEnv`/attach operations return an
invalid environment.

Filesystem, logger, and delegated-buffer destruction callbacks use
`jni_callback_guard`. It records the first outstanding callback exception under a
mutex and returns a neutral SDK result instead of unwinding through SDK code.
The next completed guarded Java-to-native call rethrows that failure to Java.
JNI exceptions retain their original Java throwable. The documented `IOException`
from `openFile` remains a missing-resource result.

## Regression test

```powershell
.\scripts\build.ps1 -Pujr.version=0.1.3-SNAPSHOT :modules:ultralight-java-platform-jni:test
```

`FilesystemWorkerTest` uses the actual native SDK with `-Xcheck:jni` and verifies:

- External CSS affects computed style and CPU rendering completes.
- The resource callback runs on a daemon worker distinct from the Java owner.
- An exception from the filesystem reaches Java as the same throwable instance.
- A copied heap buffer's release exception reaches Java without terminating the process.

The heap buffer deliberately forces synchronous release after copying. An earlier
test waited for release of a directly wrapped buffer, including closing the view
and purging memory, but the SDK retained it; that test did not exercise the intended
failure. The final test does not claim deterministic coverage of the SDK's delayed
direct-buffer destructor timing.

## DOM model callbacks

Ordinary data contexts stay on their creating thread. createDOMDataContextThreadSafe()
permits binding, synchronization, callback registration and close from workers.
Model walks, changes and actions run on the thread calling sync(); withOwnerTurn()
also runs its Runnable on the caller. Context/binding aliases share a lock, and
foreign binding arguments acquire both context locks in a fixed order.

Data-record and table wrappers stay on their acquiring thread. Post-sync tasks,
formatters, DOM events and trigger injection filters run on the renderer thread.
Formatters must not call data-binding APIs. A callback must not wait for another
thread that needs the same context. DOMTest exercises three-worker model updates,
owner-turn exceptions, opposite calls between contexts and native View detach.

## Renderer tasks and gamepad input

`postTask(Runnable)` and `postDelayedTask(double delayMillis, Runnable)` may be
called from any thread. The SDK runs the task once on the renderer thread during
a later `update()`. A task posted during an update runs in a subsequent update.
The delay is a minimum; there is no independent Java timer. A callback exception
is delivered at the renderer's update boundary. Posting from a worker does not
consume an exception from a previously executed renderer task.

Closing the renderer discards pending tasks and releases their Java references.
Posting after close throws `IllegalStateException`. DOMTest verifies FIFO,
nested posting, delay, exception transfer, concurrent posting during close, and
collection of an object captured by a discarded task.

Gamepad methods retain the normal renderer-thread requirement. Describe a slot
with `setGamepadDetails()` before sending a CONNECTED event, then send axis and
button events for that connected slot. A slot index becomes the index in
`navigator.getGamepads()`. Axis values must be finite and within [-1, 1]; button
values within [0, 1]. Worker input producers can use `postTask()` to deliver
these events to the renderer thread.

## SDK page JavaScript runtime

Owning page contexts allow `postTask()` and `runOnWorker()` from workers. These
entry points serialize against Java handle close and do not consume an earlier
renderer callback failure on the posting thread. Borrowed callback contexts
remain restricted to their callback thread and expire when the callback returns.

SDK worker callbacks use method IDs cached on the submitting Java thread, so
native worker threads need no application-class lookup. Java work errors stay
with their task until the renderer executes completion. User work/completion
references are owned by one SDK userdata holder and released on completion or
discard. Workers attach to the JVM as daemon threads and detach at native-thread
exit through the existing JniEnv mechanism.

JSAPI `emitEvent()` and `emitEventJSON()` accept posts from any thread and
serialize against API close. Argument factories run on the renderer thread,
once per receiving page, with a borrowed page context. Posting does not consume
pending renderer callback failures. JSAPI injection filters run on the renderer
thread when a page creates its JavaScript context; request API handles expire
when the callback returns.

JSClass constructor/method/property callbacks borrow page handles on the
renderer thread. Native instance destructors and Java holders run there during
deferred SDK cleanup. Instance-protection tokens can close from any thread;
after renderer destruction, the last token releases its instance on the
closing thread. Holder implementations must accommodate that teardown case.
Never enter JavaScript from an instance destructor or holder cleanup.

Download and network listeners run on the renderer thread. Download chunks and
network request metadata are copied before entering Java. TLS pin mutation is
limited to its request callback. Native frames retain both their listener and
View during Java calls; replacing the listener or closing the View from a
download callback does not free the active native frame. Backend references
keep delegates alive, and native-owned adapters link back weakly to avoid cycles.
Network interception is unavailable in the bundled Free SDK.

## Local integration build

Publish only a snapshot, never overwrite a stable version:

```powershell
.\scripts\build.ps1 -Pujr.version=0.1.3-SNAPSHOT :modules:ultralight-java-core:publishToMavenLocal :modules:ultralight-java-platform-jni:publishToMavenLocal
```

The locally built JNI main JAR contains the native payload for the build platform.
This Windows build does not publish separate Linux or macOS classifier artifacts.

SDK GCListener callbacks run on the renderer owner thread during update. Their
native/Java adapters copy GCInfo and preserve original callback exceptions.
RendererCallbackScope prevents replacing/removing the listener, closing the
renderer, or closing the environment while inside such a callback, as required
by the SDK's lifetime warning. See GC_LISTENER.md for the boolean collection
request contract, ownership and Free/Pro proof distinction.

Profiler callbacks may run concurrently on any native SDK thread. The adapter
caches JNI method IDs at installation and copies callback strings; it does not
perform application-class lookup on workers. Java delegates must be thread-safe
and keep per-thread scope stacks. Lifecycle/service replacement is blocked
inside callbacks. Deterministic native cleanup holds required delegates through
native teardown after Java wrapper invalidation. See PROFILER.md for unsigned
IDs, callback-error transfer and SDK Perfetto ownership.

AudioOutput callbacks may run concurrently on native decoder/control threads.
Native sample chunks are copied to owning Java float arrays. Method IDs are
cached at installation. Only stream-format metadata is briefly locked; no lock
spans a Java push callback, allowing flush/stop to unblock backpressure. Java
backends must implement the SDK's buffer/clock/paused-state contracts. Delegates
remain reachable through native shutdown; protected callback scopes reject
renderer/environment close and service replacement. See AUDIO_OUTPUT.md.

ThreadFactory callbacks can occur concurrently on SDK threads, including lazy
thread creation after renderer startup. They receive an owner-thread-scoped
one-shot native start request; copied metadata remains readable after expiry.
JNI method IDs are cached at installation. Actual OS handles are transferred to
SDK ownership; a post-start Java error preserves successful creation and queues
the original failure. Factory delegates remain reachable through native teardown.
See THREAD_FACTORY.md for Windows/POSIX ABI and verification.


Exception classification caches JavaScriptValueException through a weak JNI
reference resolved during JNI_OnLoad with the initiating Java classloader.
Attached SDK workers do not FindClass application exceptions while handling
another error. Class-lookup failures are transferred directly rather than
recursively resolving the classification class under its mutex. Linux
FilesystemWorkerTest verifies exact throwable identity and buffer-release errors,
and also paints/reads the SDK default surface. The weak reference is deleted
explicitly on JNI unload; static teardown does not call JNI after JVM exit.
Renderer destruction purges SDK caches on its owner thread before releasing it;
Linux raw/page JavaScript and PNG examples exit cleanly with this ordering.


FontLoader callbacks may overlap on renderer and worker threads. Java returns
immutable UltralightFontSource descriptions rather than sharing thread-bound
FontFile handles. Native callbacks copy strings/bytes, cache method IDs at
installation and preserve original errors through the callback queue. Loader
replacement is restricted to before renderer creation; native shutdown detaches
it after renderer/cache cleanup while retaining the delegate. Protected callbacks
reject closing the renderer/environment or replacing services. See FONTS.md.


Raw JavaScriptCore class callbacks also enter protected callback scopes.
Version-1000 class metadata is held in the owner runtime arena until all groups
are destroyed, including saved static functions after Java class wrapper close.
Finalizer errors queue the original Java throwable; shutdown clears class and
callback metadata before propagating it. Static function dispatch accounts for
SDK 2 beta.2's automatic-prototype legacy ABI; see RAW_JAVASCRIPT_SDK2.md.
