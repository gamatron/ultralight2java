[Ultralight](https://ultralig.ht) | [Ultralight Discord](https://chat.ultralig.ht) | [Ultralight SDK](https://docs.ultralig.ht)

# Ultralight Java with SDK

This repository is a maintained fork of [Janrupf/ultralight-java-reborn](https://github.com/Janrupf/ultralight-java-reborn), which is itself derived from the original [LabyMod/ultralight-java](https://github.com/LabyMod/ultralight-java) project.

It builds Java bindings and JNI libraries against Ultralight 2.0.0-beta.2 for Windows x64, Linux x64 and macOS arm64. The SDK is downloaded as a build input and supplied separately by applications at runtime. The repository also contains small Java examples using LWJGL.

## Project layout

- `modules/core` contains the Java API and platform abstractions.
- `modules/platform-ffm` calls the SDK C API directly on JDK 25. See [FFM setup and coverage](docs/FFM.md).
- `modules/platform-jni` contains the JNI implementation and native library build.
- `modules/native-ap` contains the annotation processor used by the JNI bindings.
- `gradle/ultralight-sdk.properties` pins the SDK version and Free package SHA-256 checksums.
- `examples` contains the GLFW, JavaScript and PNG examples.

Only our JNI shared library is packaged into native artifacts. SDK libraries, ICU data and certificates are supplied externally.

## Building

Core and JNI target Java 17. On JDK 25, `PlatformEnvironment.load()` prefers the FFM provider when
both provider JARs are present. Use `-Dujr.backend=jni` or `-Dujr.backend=ffm` to require a specific backend.
See [FFM setup and coverage](docs/FFM.md) before switching an existing application.

Requirements:

- JDK 21 for the Gradle build
- Java 17 bytecode; Windows SDK 2 requires loaded MSVC runtime DLLs version 14.40 or newer (verified with Temurin 25)
- CMake 3.25 or newer
- a 64-bit C++ toolchain

On Windows, install the Visual Studio 2022 x64 C++ Build Tools and Windows SDK.

Run the build; the matching Free Ultralight 2.0.0-beta.2 SDK is downloaded automatically:

```powershell
./scripts/build.ps1
```

The SDK cache is `.gradle-user-home/ultralight-sdk/<version>/<platform>/`. Downloads use the [official SDK API](https://ultralig.ht/docs/2.0/getting-the-sdk), verified against the checked-in SHA-256 manifest and unpacked with Java libraries; no system 7-Zip is needed. Run `./scripts/build.ps1 prepareUltralightSdk` to fill the cache. `--offline` builds reuse it and cached Gradle dependencies, or fail with the missing SDK directory. `help` and Java-only tasks do not download SDKs or configure CMake.

Pass `-Pujr.sdkDir=C:/SDK/Ultralight` to use your own compatible SDK, including a paid edition, without downloading. Relative paths resolve from the repository root. Standalone CMake builds must provide `UJR_SDK_DIR` themselves.

See [Distributing your application](docs/DISTRIBUTION.md) for the runtime layout, required files, platform requirements and Java/JVM path configuration.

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
    // JDK 25, default when both backends are installed
    implementation("net.gamatron:ultralight-java-platform-ffm:VERSION")
    // Optional JNI backend, also available on Java 17
    implementation("net.gamatron:ultralight-java-platform-jni:VERSION")
    runtimeOnly("net.gamatron:ultralight-java-platform-jni:VERSION:linux-x64")
    // Use win-x64 or mac-arm64 for the corresponding platform.
}
```

The platform JNI artifact contains the Java JNI implementation. Its classified runtime artifacts contain only our JNI shared library for one supported platform. Applications must supply the matching external SDK runtime.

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

The Java wrapper is licensed under LGPLv3; see [`LICENSE`](LICENSE). The Ultralight SDK and its native binaries are proprietary and subject to the [Ultralight license](https://github.com/ultralight-ux/Ultralight/blob/master/license/LICENSE.txt). Select the SDK edition appropriate for your application and retain its licensing files in your distribution.
