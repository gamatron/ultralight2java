# Ultralight 1.4.1 / Java / LWJGL 3.4.2

Windows x64 demo with two independent rendering paths:

- **CPU**: Ultralight bitmap, dirty-region upload, OpenGL composition.
- **GPU**: accelerated Ultralight view, JNI GPUDriver callbacks, Java/LWJGL OpenGL draw commands, direct presentation of the render-target texture. There is no CPU view surface or full-view bitmap upload.

## Run the distribution

Install a current x64 JDK and an OpenGL 3.3 graphics driver. Tested here with **Temurin 25.0.4.7** and NVIDIA OpenGL 3.3 (driver 560.94). Extract the ZIP and use PowerShell:

```powershell
./run-demo.ps1 --cpu
./run-demo.ps1 --gpu
```

The default mode is CPU. Both modes use the bundled offline HTML, JavaScript, CSS, SVG, blur, drop-shadow, gradients and animation. Resize or minimize/restore the window; try the button, Czech text input and scrollable panel. The small red corner is a color/orientation test marker.

The launcher uses `java` on PATH. Override it with `UJR_RUNTIME_JAVA_HOME`. It works from any working directory. Alternatively use `bin/ultralight-java-reborn-example-glfw.bat` with a suitable `JAVA_HOME` and pass the same mode argument.

SDK DLLs, ICU, certificates, Java dependencies, HTML and shader sources are included. The JDK and graphics driver are not included. No downloads are needed at runtime. The ZIP also contains the wrapper/SDK license files.

**Runtime detail:** the old local JDK 11.0.18 bundles an outdated `msvcp140.dll` which crashes inside WebCore 1.4.1. JNI checks the actually loaded C++ runtime (minimum 14.40) and rejects it with a readable diagnostic. Updating only the system redistributable may not replace the JDK's bundled copy. The Java demo targets Java 11 bytecode but has been tested on JDK 25. Build and runtime JDKs are intentionally separate.

## Build from source

Requirements: Gradle **8.1.1** (wrapper included), **JDK 11 for the build**, CMake >= **3.25**, Visual Studio 2022 x64 C++ Build Tools and Windows SDK. This is a Gradle/CMake project, not sbt.

Place the supplied **1.4.1-263f6bd** SDK in `sdk/`. Optional project-local CMake installation:

```powershell
python -m pip install --target .tools/python cmake==3.31.6
```

From the repository root:

```powershell
./scripts/build.ps1
./scripts/run-demo.ps1 --cpu
./scripts/run-demo.ps1 --gpu
```

The build script discovers JDK 11 under `C:/Program Files/Eclipse Adoptium`, or uses `UJR_BUILD_JAVA_HOME`. It uses project-local `.gradle-user-home` and finds CMake via `CMAKE`, `.tools/python`, the standard installation or PATH. It checks MSVC availability. Integration tasks use local JDK 25 or `UJR_RUNTIME_JAVA_HOME`. Gradle also accepts `-Pujr.runtimeJavaHome=...` and `-Pujr.sdkDir=...`; relative SDK paths resolve from the project root. Git uses per-command `-c safe.directory`.

SDK version, required files and PE x64 architecture are checked before linking. The old SDK download is removed. The first build downloads Gradle/Maven dependencies and needs network access; subsequent builds can use `--offline`. Global Java/Git settings are not changed.

Build outputs:

- `examples/glfw/build/install/ultralight-java-reborn-example-glfw/`: runnable distribution;
- `examples/glfw/build/distributions/ultralight-java-reborn-example-glfw-0.1.0-ultralight1.4.1.zip`: ZIP with both modes;
- `modules/core/build/libs/` and `modules/platform-jni/build/libs/`: wrapper JARs, including native payload in the JNI JAR;
- `examples/glfw/build/verification/`: integration screenshots.

## Verification

```powershell
./scripts/build.ps1 ':examples:ultralight-java-reborn-example-glfw:smokeTest' ':examples:ultralight-java-reborn-example-glfw:gpuSmokeTest' ':examples:ultralight-java-reborn-example-glfw:gpuFailureTest'
```

Or test an extracted ZIP from any directory:

```powershell
./run-demo.ps1 --cpu --smoke-test C:/output/cpu.png
./run-demo.ps1 --gpu --smoke-test C:/output/gpu.png
```

Both GUI tests run with `-Xcheck:jni`, open a real window, feed the same Java input handlers used by GLFW, verify native version, JavaScript results/exceptions/console callbacks, requestAnimationFrame, clicking, Unicode, backspace, wheel scrolling, odd-size resize, minimize/restore and input at device scale 2. They validate the backend contract and GL framebuffer readback, save a screenshot and exit. CPU additionally exports and checks its BGRA/alpha bitmap. Tests explicitly focus the Ultralight view so OS foreground-window policies do not affect synthetic input; physical multi-monitor DPI transitions are not claimed as tested.

The GPU failure test injects a throwing Java texture callback and verifies exception propagation and cleanup, plus rejection of driver replacement after renderer creation. GPU draw counters show actual draw commands. All five SDK shader programs compile/link; the HTML test dispatches Fill and FillPath, including SDK-generated content for CSS effects. It does not claim direct dispatch coverage of every filter shader or all HTML/CSS features.

## API and ownership

New API:

- `UltralightPlatform.version()`: version reported by the loaded library.
- `UltralightPlatform.setGPUDriver(UltralightGPUDriver)`: install before renderer creation; null selects CPU-only operation.
- `UltralightRenderer.refreshDisplay(displayId)`: call each displayed frame before `render()`; required in 1.4.1 for animation and smooth scroll.
- `UltralightView.renderTarget()`: immutable texture/UV snapshot for accelerated views.
- `UltralightGPUDriver`, `GPUCommandLayout`, `UltralightRenderTarget`: versioned GPU callback interface and data layout.

Keep Ultralight calls on the owning thread. Close presentation resources/windows, then the Ultralight environment while the driver's GL context still exists, then the application GPU driver and finally its context. The example does this automatically. JNI collectors are retained until collection and disposed in dependency order at shutdown. Native extraction directories are unique per environment, so simultaneous JVMs cannot overwrite loaded DLLs or delete each other's files. Windows may keep loaded DLL files locked until process exit.

Objects become invalid after environment close and must not be used again. One environment represents one application lifetime; reinitialization in the same JVM is outside this implementation. Environment close is idempotent.

The existing Java API and all previous configuration fields remain. ConsoleMessage 1.4.1 is adapted to the legacy scalar callback; additional source categories map to OTHER. New download/network APIs are not exposed. Only Windows x64 is packaged and verified.

See the repository's `docs/GPU.md` for the GPU adapter contract and limitations.
