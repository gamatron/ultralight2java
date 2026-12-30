# JDK 25 Foreign Function and Memory backend

Use the matching core and platform-ffm JARs and the external Ultralight 2.0.0-beta.2 runtime.
The FFM module has no dependency on platform-jni, a native classifier or a C++ toolchain.
Build with JDK 21 available for Gradle buildSrc and JDK 25 installed as a Gradle toolchain.

```sh
./gradlew -Pujr.ffm :modules:ultralight-java-platform-ffm:build
```

The module is also included automatically when Gradle runs on JDK 25. The test task normally
uses the configured SDK. To test against an unpacked runtime without development headers, add
`-Pujr.runtimeDir=/path/to/runtime`. The runtime has the [same layout](DISTRIBUTION.md) as for JNI.
For a project dependency use `implementation(project(":modules:ultralight-java-platform-ffm"))`.

For classpath applications pass these JVM options and call the existing `PlatformEnvironment.load()`.

```text
--enable-native-access=ALL-UNNAMED -Dujr.ultralightDir=/path/to/runtime
```

| Installed providers | JVM | Automatic selection |
| --- | --- | --- |
| JNI | 17+ | JNI |
| FFM or both | 25+ on Linux x64, Windows x64 or macOS arm64 | FFM |
| Both | 17–24 | JNI |

Order on the classpath does not change the selection. Only the FFM service entry point targets Java 17.
Use `-Dujr.backend=ffm` or `-Dujr.backend=jni` to force a provider. Unknown or unavailable providers fail.
Loading errors are propagated. No call falls back to another provider. Use one backend per process.

## Coverage

The FFM implementation covers platform configuration, filesystem, logging, font loading, plain-text
clipboard, sessions, views, load callbacks, basic view callbacks, input, CPU pixels and the GPU driver.
Use the renderer thread and close handles in dependency order. Keep the application GPU driver alive
through environment cleanup. See [GPU driver](GPU.md) for the packed Java buffer contract.
C command records are repacked and projected using `ulApplyProjection`. Borrowed buffers expire at
callback return, even when the driver reuses the same command storage for later submissions.
Java exceptions are captured at the native boundary and reported back on the renderer thread.

Page DOM support includes selectors, traversal, lists, mutation, classes, styles, form controls, ranges
and selection. Attribute reads reuse a per-thread buffer, retry large reads and preserve embedded NUL
in returned values. Attribute names are C strings. The names `class`, `style` and `id` are encoded once.
Generated DOM and page JS calls use exact method handle signatures. Temporary argument and error
slots are private to each thread and nesting depth so that callbacks can enter the binding again.
Only synchronous downcalls may use these slots. Copy any data that must survive the call.
Run `python3 scripts/generate-ffm-dom.py` after regenerating the core DOM declarations and JNI call sites.
The generator reads the checked-in sources. Building and running the module needs neither Python nor JNI.

Page JavaScript supports evaluation, primitive values, property access, function calls, DOM conversion
and copied script errors. Use JNI for raw JavaScriptCore, native script callbacks, advanced JS objects,
typed buffers, promises, DOM event listeners, triggers and data binding. FFM also lacks custom surfaces,
bitmap and image factories, rich clipboard payloads, child/inspector view callbacks, advanced editor,
network and download listeners, gamepads and some renderer diagnostics and task APIs.
Unsupported operations use the existing optional API contract or throw `UnsupportedOperationException`.

The two modules run the same `BackendTest` in isolated JVMs. It exercises DOM without page scripting,
the page JS bridge and GPU command delivery using a recording driver. It does not validate physical
GPU output. Linux x64 is the tested ABI. Windows x64 and macOS arm64 still need native verification.

The SDK can retain shared textures without sending a final destroy callback. As in the GLFW example,
release any remaining driver-owned textures when closing the application driver after the environment.
