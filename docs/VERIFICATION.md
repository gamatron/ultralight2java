# Verification record — 2026-09-15

Previous verification was performed on Windows 11 x64 with Ultralight SDK 1.4.1. This checkout now targets the 1.4.0 SDK; the native rebuild was not runnable in the current sandbox because no C++ compiler is installed.

| Check | Result |
| --- | --- |
| Java compilation and static layout checks | PASS (core; OpenGL driver manual compile) |
| CPU integration test with `-Xcheck:jni` | NOT RUN |
| GPU integration test with `-Xcheck:jni` | NOT RUN |
| Throwing GPU callback propagates to Java and cleans up | PASS |
| Extracted CPU and GPU distribution, working directory outside repository | PASS |
| Original JavaScript custom-class example and finalization | NOT RUN |
| Simultaneous CPU demo and JavaScript JVM, isolated native extraction | NOT RUN |
| Missing SDK, wrong version and non-x64 SDK rejected by CMake | STATICALLY CHECKED |
| Old bundled Microsoft runtime rejected before SDK execution | 1.4.1-only check |

The earlier 1.4.1 rendering run is retained as historical evidence only; it does not verify the current 1.4.0 ABI/layout.

The 1.4.0 adapter uses the two legacy Fill/FillPath GLSL programs shipped in `sdk/shaders/glsl`; the native build must be rerun before claiming runtime shader verification.

Reproduction commands are in DEMO.md (README.md inside the ZIP). Local evidence is under `build/verification`, with Gradle test screenshots under `examples/glfw/build/verification`. These generated logs/images are not committed.
