# Verification — 2026-10-07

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
| Native Editor copy/paste: Unicode, HTML, source URL, binary payload input | PASS |
| New RG8/RGBA16F/RGBA16UI/RGBA32F bitmap formats | PASS |
| Custom padded-row CPU surface, scroll both directions, padding intact | PASS |
| Linux/macOS native builds and runtime | NOT RUN locally |
| CI workflow after migration | NOT RUN remotely |

Logs are in build/sdk2-final-checks.log, build/sdk2-dom-clipboard.log and build/sdk2-verification.log. Screenshots are in log/. Generated logs/images are not committed. The 395 generated DOM methods do not cover every SDK declaration; docs/DOM_BINDING_COVERAGE.txt records outstanding adapters. Thread-safe DOM context creation/owner turns, JS interop, injection filters, additional listeners and renderer task scheduling remain migration work. Basic model synchronization, nested record lifetime and post-sync task ordering passed in build/sdk2-data-final.log. Output-structure adapters passed in build/sdk2-values-test.log; model change/format callbacks passed in build/sdk2-format-test.log. Tables passed in build/sdk2-tables-test.log, action payloads in build/sdk2-actions-test.log, and HTML row actions in build/sdk2-row-actions-test.log. The updated JavaScript-disabled PNG example passed in build/sdk2-data-png.log; log/sdk2-dom-data.png was visually inspected. The installed GPU distribution also passed from another working directory (build/sdk2-distribution-run.log).

Reproduce the full build and GUI checks:

```powershell
./scripts/build.ps1 build ':examples:ultralight-java-example-glfw:smokeTest' ':examples:ultralight-java-example-glfw:gpuSmokeTest' ':examples:ultralight-java-example-glfw:gpuFailureTest' ':examples:ultralight-java-example-javascript:run'
./scripts/build.ps1 ':examples:ultralight-java-example-png:run' '--args=--offline C:/output/dom.png'
```
