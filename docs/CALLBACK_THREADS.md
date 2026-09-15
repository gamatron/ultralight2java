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

## Local integration build

Publish only a snapshot, never overwrite a stable version:

```powershell
.\scripts\build.ps1 -Pujr.version=0.1.3-SNAPSHOT :modules:ultralight-java-core:publishToMavenLocal :modules:ultralight-java-platform-jni:publishToMavenLocal
```

The locally built JNI main JAR contains the native payload for the build platform.
This Windows build does not publish separate Linux or macOS classifier artifacts.
