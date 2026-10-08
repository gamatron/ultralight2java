# SDK 2 ThreadFactory

`UltralightPlatform.setThreadFactory` installs a Java `UltralightThreadFactory`
before the first renderer is created. `threadFactory()` returns the delegate.
The SDK invokes it whenever it needs a covered native thread; creation can be
lazy and callbacks can run concurrently on SDK threads. The factory covers
script/compiler/GC/network/resource threads, not every thread in the process.
All seven SDK ThreadType values are exposed in declaration order.

A callback receives `UlThreadRequest`: copied nullable name/type metadata and a
borrowed, one-shot start capability. Call `startNativeThread()` to keep the SDK
name, or `startNativeThread(name)` to choose an OS name. A null name leaves OS
naming alone; embedded NUL is rejected. The callback's thread is the only thread
allowed to start the request. The capability expires when the callback returns,
including exceptional return; name/type/created metadata remain readable.
SDK entry-point and data pointers never escape to Java as callable addresses or
a Runnable. A Java Thread is not a valid SDK native joinable thread handle.

The native helper uses `_beginthreadex` on Windows and joinable `pthread_create`
on POSIX. Windows returns the real OS thread ID and HANDLE, not a Java thread ID.
POSIX supplies unique uint32 IDs and the actual pthread_t handle converted to
SDK uint64 representation, handling both pointer and integer pthread_t types.
The resulting `UlCreatedThread` record contains copied ID/handle metadata. The
SDK owns the native handle and joins/releases it; Java must not close/join it.
Thread naming is best effort; Linux/macOS OS-length limits are applied at UTF-8
code-point boundaries. Naming failure does not prevent the SDK entry point.

Returning without starting reports unsuccessful creation. Starting then throwing
must still report successful native creation: otherwise the SDK could free
entry-point data that the new thread is using. Native request state records this
independently of Java result construction, so even a Java exception/OOM after
native start preserves the valid SDK result. The original callback failure is
transferred through the existing JNI callback-error boundary. The native start
method does not consume unrelated queued callback errors.

The native factory caches its Java method ID at installation, avoiding worker
application-class lookup. Its bridge holds a weak Java delegate; the platform
retains that delegate until shutdown, including temporary strong retention
through native cleanup after wrapper invalidation. The factory cannot be
replaced/removed after renderer creation. Close the environment to destroy the
renderer before clearing the factory. Lifecycle destruction and callback-service
replacement are rejected inside factory callbacks before entering JNI cleanup.

```java
platform.setThreadFactory(request -> {
    UlCreatedThread thread = request.startNativeThread();
    // Track thread.id(), request.name(), request.type(); do not close thread.handle().
});
```

Verification includes actual SDK delivery on Windows Free SDK:

- build/sdk2-thread-factory-test.log: SDK callbacks, actual native starts, copied
  metadata, one-shot behavior, foreign-thread rejection and scope expiration.
  A Web Worker still returns 42 after its Java factory throws immediately after
  starting it, while the original exception reaches JNI unchanged.
- build/sdk2-native-thread-probe.log: actual Windows ID/HANDLE correspondence,
  join, Unicode thread name, exactly-once entry execution, duplicate rejection,
  unstarted invalid entry and valid ownership after a post-start exception.
- The page JavaScript example uses the factory and an actual Web Worker.
- build/sdk2-thread-factory-pro-syntax.log checks platform service plumbing with
  MEDIA/PROFILER enabled together. This is syntax proof only for those paid APIs.

CMake links Threads::Threads for POSIX portability. Linux/macOS thread creation,
joining and runtime behavior still need native verification on those platforms.
WSL Ubuntu 24.04 with Temurin 25 is available locally; a C++ toolchain is not yet
installed there. Windows OS headers are isolated in NativeThread.cpp so their
macros do not contaminate SDK/JNI generated identifiers.
