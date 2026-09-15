[Ultralight Discord](https://chat.ultralig.ht) | [Ultralight Upstream](https://github.com/Ultralight-ux/Ultralight)

# Ultralight Java Reborn

###### Complete rewrite of the original Java wrapper for the [Ultralight](https://ultralig.ht) web engine

## Local Ultralight 1.4.0 port (Windows/Linux x64)

This checkout builds against the SDK in `sdk/` and includes an offline Java / LWJGL **3.4.2** demo.
Both CPU bitmap rendering and real GPU rendering through a Java/LWJGL OpenGL GPUDriver are implemented.

```powershell
./scripts/build.ps1
./scripts/run-demo.ps1 --cpu
./scripts/run-demo.ps1 --gpu
```

See [build, runtime and verification instructions](docs/DEMO.md). Build uses Gradle 9.7.1 on JDK 21 and targets JDK 17; the demo is tested on JDK 25.

# About

This project is a Java wrapper for the [Ultralight](https://ultralig.ht) web engine which focuses on providing a 
simple, easy-to-use, and lightweight API for embedding web content in Java applications.

## What is Ultralight?

Ultralight is a lightweight, cross-platform, standards-compliant HTML UI engine. It's not a full browser, it's
designed specifically for creating native applications with HTML, CSS, and JavaScript. Ultralight is written in C++
and meant to be embedded into native applications (on desktop or console platforms). It's a great solution for
projects that want a UI that runs off of HTML but doesn't want to deal with the complexity of embedding a full
browser like Chromium or WebKit.

## What makes Ultralight Java Reborn different from other solutions?

Other than solutions like JCEF and the JavaFX WebView, Ultralight is meant to be embedded into applications and
games. As such, it focuses on speed and integration with custom code. Ultralight Java Reborn is a wrapper around
the Ultralight C++ API.

## Contact

If you have any questions, feel free to join the [Ultralight Discord](https://chat.ultralig.ht) and ask in the
`#java` channel.

# Using the library

Releases are published to GitHub Packages in [gamatron/ultralight-java-with-sdk](https://github.com/gamatron/ultralight-java-with-sdk/packages).
GitHub Packages requires authentication. Configure a GitHub username and a token with package read access for consuming the artifacts.

## Gradle

Add the repository:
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
```

Add the dependencies:
```kotlin
dependencies {
    // Java libraries, these are needed for compilation and runtime
    implementation("net.gamatron:ultralight-java-reborn-core:VERSION")
    implementation("net.gamatron:ultralight-java-reborn-platform-jni:VERSION")

    // The native libraries, these are needed for runtime only (they contain no Java code)
    runtimeOnly("net.gamatron:ultralight-java-reborn-platform-jni:VERSION:linux-x64")
    // or win-x64, mac-x64, or just add all 3 as dependencies
}
```

## Maven

Add the repository:
```xml
<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/gamatron/ultralight-java-with-sdk</url>
    </repository>
</repositories>
```

Add the dependencies:
```xml
<dependencies>
    <dependency>
        <!-- Core library -->
        <groupId>net.gamatron</groupId>
        <artifactId>ultralight-java-reborn-core</artifactId>
        <version>VERSION</version>
    </dependency>
    <dependency>
        <!-- Platform JNI library -->
        <groupId>net.gamatron</groupId>
        <artifactId>ultralight-java-reborn-platform-jni</artifactId>
        <version>VERSION</version>
    </dependency>
    <dependency>
        <!-- Platform JNI natives -->
        <groupId>net.gamatron</groupId>
        <artifactId>ultralight-java-reborn-platform-jni</artifactId>
        <version>VERSION</version>
        <classifier>linux-x64</classifier>
        <scope>runtime</scope> <!-- Only required at runtime, contains no Java code -->
        <!-- or win-x64, mac-x64, or just add all 3 as dependencies -->
    </dependency>
</dependencies>
```

# Licensing

This wrapper is licensed under the LGPLv3 license. See the [LICENSE](LICENSE) file for more information.

**However, Ultralight itself requires a commercial license for use in commercial products.** See the
official [Ultralight website](https://ultralig.ht) for more information.

Moreover, some of the Jar files produced by this project contain the non-free proprietary binaries of Ultralight.

