# Distributing your application

Use the **2.0.0-beta.2** SDK for each target platform and the edition appropriate to your application. Copy `VERSION.txt`, the runtime contents of `bin/`, `resources/`, and `license/` into your distribution:

```text
app/
  lib/                 Java dependencies and matching JNI classifier JAR
  ultralight/
    VERSION.txt
    bin/               SDK shared libraries for this platform
    resources/
      icudt67l.dat
      cacert.pem
    license/
      EULA.txt
      LICENSE.txt
      NOTICES.md
```

| Classifier | SDK API platform | Required files in `ultralight/bin/` |
| --- | --- | --- |
| `win-x64` | `windows-x64` | `UltralightCore.dll`, `WebCore.dll`, `Ultralight.dll`, `AppCore.dll` |
| `linux-x64` | `linux-x64` | `libUltralightCore.so`, `libWebCore.so`, `libUltralight.so`, `libAppCore.so` |
| `mac-arm64` | `macos-arm64` | `libUltralightCore.dylib`, `libWebCore.dylib`, `libUltralight.dylib`, `libAppCore.dylib` |

Retain any additional runtime dependencies shipped in the selected SDK's `bin/`, including symlinks. Headers, Windows import `.lib` files, samples, tools and inspector assets are not required for this basic runtime. Custom GPU drivers need their own shader assets; the GLFW example packages generated GLSL in its own JAR.

## Selecting the runtime directory

The directory is selected in this order:

1. `CommonPlatformOptions.ultralightDirectory(Path)` passed before initialization.
2. JVM property `-Dujr.ultralightDir=/absolute/path/to/ultralight`.
3. `./ultralight` relative to the process working directory.

```java
import java.nio.file.Path;
import net.gamatron.ujr.core.platform.PlatformEnvironment;
import net.gamatron.ujr.core.platform.option.PlatformEnvironmentOption;
import net.gamatron.ujr.core.platform.option.PlatformEnvironmentOptionContainer;
import net.gamatron.ujr.core.platform.option.std.CommonPlatformOptions;

var options = new PlatformEnvironmentOptionContainer();
options.addOption(new PlatformEnvironmentOption<>(CommonPlatformOptions.class,
    new CommonPlatformOptions().ultralightDirectory(Path.of("/my/app/ultralight"))));
PlatformEnvironment.load(options);
```

The SDK version, required libraries and resources are checked before loading. SDK files remain in place and are never deleted by the wrapper. Only our JNI library is extracted from the classifier JAR into the wrapper's temporary directory. No runtime downloads occur.

`UltralightResources.getResource("icudt67l.dat")` and `getResource("cacert.pem")` return external file URIs. Existing example filesystem bridges work with `resourcePathPrefix("resources/")`. With a disk-backed filesystem, configure `resourcePathPrefix` to point to the SDK resources within that filesystem.

## Platform requirements and examples

Windows requires a compatible loaded Microsoft C++ runtime **14.40 or newer**, tested with Temurin 25. Install the Visual C++ 2022 x64 Redistributable as needed. Linux beta.2 requires glibc 2.31 or newer and an X11 desktop/XWayland. macOS uses the arm64 SDK; Intel macOS is unsupported by the current classifiers. Dependency load errors name the failing file and retain the original system loader exception.

All examples' `installDist` tasks create the layout above. Start standard launchers with the distribution root as your working directory, or set the JVM property to an absolute path. The GLFW `run-demo.ps1` selects its adjacent SDK directory automatically, including when started from another working directory.

For application distributions use the SDK edition appropriate to your license. Retain `license/` from that SDK. Downloading Free SDK as a build input does not grant additional rights to your application.
