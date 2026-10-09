# SDK 2 migration — remaining work

Resumed on 2026-10-09. Baseline commit is 1ca8e33 (SDK v2 bindings almost
complete), on sdk-v2. The Linux, font and raw JavaScriptCore changes below are uncommitted.

## Current evidence

- Windows full build/Javadocs: build/sdk2-class-full-windows-verified.log.
  Seven JNI tests passed; the additional Linux-only order test was skipped.
  CPU/GPU smoke, GPU failure cleanup, raw JavaScript and offline PNG passed in
  the same run. The page/DOM example passed separately:
  build/sdk2-class-page-windows-verified.log.
- Linux strict compile/link/install: build/sdk2-class-complete-linux-build.log.
  All eight JNI tests passed: build/sdk2-class-complete-linux-tests.log.
  This includes DOM, real font glyphs, callback failures/lifetime and the
  isolated raw-JSC-before-renderer guard.
- Linux raw/page JavaScript and offline PNG:
  build/sdk2-class-complete-linux-examples.log.
- macOS native/runtime, paid-only runtime and Linux GLFW GPU remain unverified.

## Fixes in this phase

The Linux filesystem failure was a classloader lookup deadlock: exception
classification attempted to load JavaScriptValueException from an attached SDK
worker, then reentered the same locked class resolver for the lookup error.
JNI_OnLoad now resolves a weak classification reference with the initiating
classloader. Class lookup errors are wrapped directly, without recursive
classification. The weak reference is explicitly deleted on JNI unload; no
static destructor calls JNI after JVM exit.

SDK Linux RTTI uses libc++abi while JNI is built with GCC/libstdc++. Exact type
checks replace unsafe dynamic_cast traversal for native/Java surface recognition.
Renderer cleanup now purges SDK caches on the renderer owner thread before
releasing it. This resolves the observed post-cleanup Linux example crashes.
A direct SDK C++ ImageSource/font/worker probe did not reproduce the Java process
shutdown failure, so no standalone SDK defect is claimed.

## Font completion

FontFile's 10 exports and FontLoader's 3 callbacks are bound. All 6 tests passed
on Windows and Linux (build/sdk2-font-complete-windows-tests.log and
build/sdk2-font-complete-linux-tests.log). The loader test renders real glyph ink
from in-memory cambria.ttc face 1 on Windows and DejaVuSans.ttf face 0 on Linux,
preserves exact callback exceptions and rejects protected lifecycle changes.
See FONTS.md and FONT_BINDING_COVERAGE.txt for copies/ownership and API scope.

## Raw JavaScriptCore completion

The 19 new JS_EXPORT declarations are classified explicitly: 17 typed public
mappings and 2 internal native class metadata helpers. The raw APIs now cover actual
functions/callback data, bulk properties and own entries, descriptors/freeze,
typed errors/details, Promise inspection, external memory hints and ArrayBuffer
detach. Raw Java JSClass now uses version-1000 metadata and callbacks, with a
legacy static-function thunk for the pinned beta's automatic-prototype ABI bug. See RAW_JAVASCRIPT_SDK2.md and
RAW_JAVASCRIPT_BINDING_COVERAGE.txt. This is distinct from DOM's 504-method scope.

Extended raw classes are tested for inheritance, global-class initialization,
Unicode methods, automatic/direct prototypes, saved methods after wrapper close,
protected lifecycle operations and exact initialize/finalizer failures. Callback
metadata and native class references are released at runtime close. SDK-only
probes confirm the beta's static-function ABI bug on Windows/Linux and the Linux
raw-JSC-before-renderer crash. The binding adapts the former and rejects the
latter with IllegalStateException; renderer-first operation remains supported.
See RAW_JAVASCRIPT_SDK2.md for the exact lifetime and initialization contracts.

## Remaining verification limits

macOS ARM native build/runtime and paid-only runtime evidence require environments
that are not available in this workspace. Linux GLFW GPU was not exercised by
these CPU examples. Native class metadata slots remain internal; no public Java
void* setter is introduced.

Bitmap helpers are complete; see BITMAP.md for metadata, allocation limits,
compressed storage, PNG conversion and owning-buffer lifetime contracts.

## Local Linux toolchain

All packages are extracted under .tools/linux-sdk2-toolchain/root. No global
packages were installed. The local build script is
.tools/linux-sdk2-toolchain/build.sh, invoked with:

```powershell
wsl.exe -d Ubuntu -- bash /mnt/c/Dev/ultralight-java-with-sdk/.tools/linux-sdk2-toolchain/build.sh
```

It sets JAVA_HOME to /usr/lib/jvm/temurin-25-jdk-amd64, uses a project sysroot,
keeps CMake output in build/linux-cmake and installs to build/linux-prefix.
Existing portable generated JNI headers are read from the Windows Gradle header
output. Do not edit/regenerate sources or headers while either build compiles.

No commit or push was performed in this phase. Generated runtime logs are
backed up under build/; tracked example logs are restored after verification.
After every Linux native install, regenerate the test resource hashes using
py -3 build/package-linux-test-resources.py. The project-local test.sh and
examples.sh harnesses isolate Linux resources from the Windows Gradle artifacts.
