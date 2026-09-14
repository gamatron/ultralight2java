# Verification record — 2026-09-14

Tested on Windows 11 x64, NVIDIA OpenGL 3.3 (driver 560.94), Ultralight SDK 1.4.1-263f6bd and LWJGL 3.4.2. Build: Gradle 8.1.1, Temurin 11.0.18, MSVC 14.43, CMake 3.31.6. Runtime: Temurin 25.0.4.

| Check | Result |
| --- | --- |
| All Java modules and JNI Release build | PASS |
| CPU integration test with `-Xcheck:jni` | PASS |
| GPU integration test with `-Xcheck:jni` | PASS |
| Throwing GPU callback propagates to Java and cleans up | PASS |
| Extracted CPU and GPU distribution, working directory outside repository | PASS |
| Original JavaScript custom-class example and finalization | PASS |
| Simultaneous CPU demo and JavaScript JVM, isolated DLL extraction | PASS |
| Missing SDK, wrong version and non-x64 DLL rejected by CMake | PASS |
| Old bundled Microsoft runtime rejected before SDK execution | PASS |

Both rendering tests verify JavaScript, exceptions, console callbacks, animation, click, Unicode, backspace, wheel scrolling, resize to 997 x 751, minimize/restore, framebuffer readback and input at device scale 2. CPU also checks its bitmap. The final GPU run executed 2,286 draws across 95 command lists and released resources cleanly. Screenshots were visually inspected.

Input checks exercise the application's GLFW input handlers synthetically. Physical multi-monitor DPI transitions were not tested. All five GPU shader programs compile/link; observed draw commands exercise Fill and FillPath, not every filter shader directly. This is a working Windows demo backend with a dedicated GL context, not exhaustive browser or driver conformance coverage.

Reproduction commands are in DEMO.md (README.md inside the ZIP). Local evidence is under `build/verification`, with Gradle test screenshots under `examples/glfw/build/verification`. These generated logs/images are not committed.
