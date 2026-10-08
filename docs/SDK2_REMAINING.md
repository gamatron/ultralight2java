# SDK 2 migration — resume checklist

Paused again at the user's computer-shutdown request after completing bitmap
metadata/compression/PNG bindings and the PNG example migration. No processes
remain running. Work is uncommitted on sdk-v2.

## Current evidence

- Windows full build and all 6 JNI tests passed with the bitmap additions:
  build/sdk2-bitmap-verified.log. Focused pixel/PNG checks:
  build/sdk2-bitmap-encoding-test.log.
- Updated offline PNG example passed after the full build:
  build/sdk2-bitmap-example-build.log. Output SHA256 remained
  27212C83527CE418168F54ACA642EB9DC78A6B7874A72F5970B47800E3357280.
- Linux bitmap JNI compile/link/install passed:
  build/sdk2-bitmap-linux-build.log.
- Linux JSContextLockTest passed, including BigInt. FilesystemWorkerTest loads
  CSS on a real daemon SDK worker but fails to deliver its IllegalStateException
  to renderer.update(). Latest evidence: build/sdk2-callback-diagnostic2-runtime.log.
  Temporary native/test println diagnostics were removed from source before pausing.
  Linux installed test artifact still contains diagnostic prints; rebuild before
  the next verification. No root cause or fix is claimed.
- Windows focused FilesystemWorkerTest passed with the portable OpenFile failure
  fixture: build/sdk2-filesystem-portable-test.log. The additional navigation wait
  was compiled for the Linux diagnostic run; the final cleanup needs verification.
- Linux pixel buffer and DOM fixtures have not run: the sequential harness stops
  at the filesystem failure. macOS native/runtime and paid-only runtime remain
  unverified.

## Next concrete work

1. Diagnose Linux filesystem callback exception transfer. The Java callback throws
   in OpenFile, but temporary prints in the native OpenFile catch/callback queue
   did not appear. Verify the loaded library and JNI exception path before assuming
   a queue defect. Preserve actual worker, exact throwable and buffer release checks.
2. Rebuild native Linux artifacts, run py -3 build/package-linux-test-resources.py,
   then run .tools/linux-sdk2-toolchain/test.sh. The script accepts fixture names
   to run DOMTest and ffi.JNIUlNativePixelBufferTest independently.
3. Audit FontFile face-index additions and remaining SDK/JavaScriptCore declarations.
   The 504-method DOM/JS coverage is scoped, not every SDK API family.
4. Verify Linux examples and obtain macOS ARM build/runtime evidence where possible.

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

All work is left in the working tree on sdk-v2; no commit or push was performed
in this phase. Generated runtime logs from the last examples were backed up
under build/ and the two tracked example logs were restored.
