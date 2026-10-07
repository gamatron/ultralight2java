[Ultralight](https://ultralig.ht) | [Ultralight Discord](https://chat.ultralig.ht) | [Ultralight SDK](https://docs.ultralig.ht)

# Ultralight Java with SDK

This repository is a maintained fork of [Janrupf/ultralight-java-reborn](https://github.com/Janrupf/ultralight-java-reborn), which is itself derived from the original [LabyMod/ultralight-java](https://github.com/LabyMod/ultralight-java) project.

It packages the Java wrapper together with the Ultralight 2.0.0-beta.2 SDK and builds the JNI platform libraries for Windows, Linux and macOS. The repository also contains small Java examples using LWJGL.

## Project layout

- `modules/core` contains the Java API and platform abstractions.
- `modules/platform-jni` contains the JNI implementation and native library build.
- `modules/native-ap` contains the annotation processor used by the JNI bindings.
- `sdk` contains the Ultralight SDK used as a build input.
- `examples` contains the GLFW, JavaScript and PNG examples.

The SDK libraries in `sdk` are build inputs. Project outputs are written below `build` and are packaged into the platform-specific JNI artifacts.

## Building

Requirements:

- JDK 21 for the Gradle build
- Java 17 bytecode; Windows SDK 2 requires loaded MSVC runtime DLLs version 14.40 or newer (verified with Temurin 25)
- CMake 3.25 or newer
- a 64-bit C++ toolchain

On Windows, install the Visual Studio 2022 x64 C++ Build Tools and Windows SDK.

Place the matching Ultralight 2.0.0-beta.2 SDK in `sdk/`, then run:

```powershell
./scripts/build.ps1
```

The GLFW demo can be run with either the CPU or GPU rendering path:

```powershell
./scripts/run-demo.ps1 --cpu
./scripts/run-demo.ps1 --gpu
```

More detailed demo and verification instructions are in [`docs/DEMO.md`](docs/DEMO.md).
Native DOM usage and current API coverage are in [`docs/DOM.md`](docs/DOM.md).

## Using the published artifacts

Releases are published to [GitHub Packages](https://github.com/gamatron/ultralight-java-with-sdk/packages). GitHub Packages requires authentication with a GitHub token that has package read access.

### Gradle

```kotlin
repositories {
    maven {
        name = "GitHubPackages"
        url = uri("https://maven.pkg.github.com/gamatron/ultralight-java-with-sdk")
        credentials {
            username = providers.gradleProperty("gpr.user").orNull
                ?: System.getenv("BUILD_USERNAME")
            password = providers.gradleProperty("gpr.key").orNull
                ?: System.getenv("BUILD_TOKEN")
        }
    }
}

dependencies {
    implementation("net.gamatron:ultralight-java-core:VERSION")
    implementation("net.gamatron:ultralight-java-platform-jni:VERSION")
    runtimeOnly("net.gamatron:ultralight-java-platform-jni:VERSION:linux-x64")
    // Use win-x64 or mac-arm64 for the corresponding platform.
}
```

The platform JNI artifact contains the Java JNI implementation. Its classified runtime artifacts contain the native libraries for one supported platform.

### Maven

Configure the GitHub Packages repository:

```xml
<repository>
    <id>github</id>
    <url>https://maven.pkg.github.com/gamatron/ultralight-java-with-sdk</url>
</repository>
```

Then add the same artifacts using the usual Maven coordinates:

```xml
<dependency>
    <groupId>net.gamatron</groupId>
    <artifactId>ultralight-java-core</artifactId>
    <version>VERSION</version>
</dependency>
<dependency>
    <groupId>net.gamatron</groupId>
    <artifactId>ultralight-java-platform-jni</artifactId>
    <version>VERSION</version>
</dependency>
<dependency>
    <groupId>net.gamatron</groupId>
    <artifactId>ultralight-java-platform-jni</artifactId>
    <version>VERSION</version>
    <classifier>linux-x64</classifier>
    <scope>runtime</scope>
</dependency>
```

Replace `linux-x64` with `win-x64` or `mac-arm64` as needed.

## Licensing

The Java wrapper is licensed under LGPLv3; see [`LICENSE`](LICENSE). The Ultralight SDK and its native binaries are proprietary and subject to the [Ultralight license](https://github.com/ultralight-ux/Ultralight/blob/master/license/LICENSE.txt). Check the Ultralight license before using the bundled SDK in a commercial product.
