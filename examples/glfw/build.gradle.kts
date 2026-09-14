import org.apache.tools.ant.taskdefs.condition.Os

plugins {
    id("application")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

repositories {
    mavenCentral()
}

application {
    mainClass.set("net.janrupf.ujr.example.glfw.GLFWExample")
    applicationDefaultJvmArgs = listOf("-Xcheck:jni")

    if (Os.isFamily(Os.FAMILY_MAC)) {
        applicationDefaultJvmArgs += listOf("-XstartOnFirstThread")
    }
}

fun lwjglDep(name: String? = null): String {
    return if (name == null) {
        "org.lwjgl:lwjgl"
    } else {
        "org.lwjgl:lwjgl-$name"
    }
}

fun lwjglNativeDep(name: String? = null): String {
    val libName = if (name == null) {
        "lwjgl"
    } else {
        "lwjgl-$name"
    }

    return if (Os.isFamily(Os.FAMILY_UNIX)) {
        "org.lwjgl:$libName::natives-linux"
    } else if (Os.isFamily(Os.FAMILY_WINDOWS)) {
        "org.lwjgl:$libName::natives-windows"
    } else if (Os.isFamily(Os.FAMILY_MAC)) {
        "org.lwjgl:$libName::natives-macos"
    } else {
        throw IllegalStateException("Unsupported OS")
    }
}

dependencies {
    implementation(project(":modules:ultralight-java-reborn-core"))
    runtimeOnly(project(":modules:ultralight-java-reborn-platform-jni"))

    // LWJGL
    implementation(platform("org.lwjgl:lwjgl-bom:3.4.2"))

    implementation(lwjglDep())
    runtimeOnly(lwjglNativeDep())
    implementation(lwjglDep("glfw"))
    runtimeOnly(lwjglNativeDep("glfw"))
    implementation(lwjglDep("opengl"))
    runtimeOnly(lwjglNativeDep("opengl"))

    // Only used in the example, not required for Ultralight Java Reborn
    implementation(platform("org.apache.logging.log4j:log4j-core:2.20.0"))
    implementation("org.apache.logging.log4j:log4j-api")
    runtimeOnly("org.apache.logging.log4j:log4j-core")
}

distributions {
    main {
        contents {
            from(rootProject.file("scripts/run-demo.ps1"))
            from(rootProject.file("docs/GPU.md")) { into("docs") }
            from(rootProject.file("docs/VERIFICATION.md")) { into("docs") }
            from(rootProject.file("docs/DEMO.md")) { rename { "README.md" } }
            from(rootProject.file("LICENSE")) { into("licenses/wrapper") }
            from(rootProject.file(project.findProperty("ujr.sdkDir") ?: "sdk").resolve("license")) {
                into("licenses/ultralight")
            }
        }
    }
}

tasks.named<ProcessResources>("processResources") {
    val sdkRoot = rootProject.file(project.findProperty("ujr.sdkDir") ?: "sdk")
    val generatedShaders = sdkRoot.resolve("shaders/generated/temp")
    if (generatedShaders.isDirectory) {
        from(generatedShaders) {
            include("*.glsl")
            into("ultralight-shaders")
        }
    } else {
        from(sdkRoot.resolve("shaders/glsl")) {
            include("shader_*.h")
            into("ultralight-shaders")
        }
    }
}

fun integrationTask(name: String, entrypoint: String, arguments: List<String>) {
    tasks.register<JavaExec>(name) {
        dependsOn("classes")
        classpath = sourceSets.main.get().runtimeClasspath
        mainClass.set(entrypoint)
        val runtimeHome = providers.gradleProperty("ujr.runtimeJavaHome").orNull
        if (runtimeHome != null) {
            val executable = if (Os.isFamily(Os.FAMILY_WINDOWS)) "java.exe" else "java"
            setExecutable(file("$runtimeHome/bin/$executable").absolutePath)
        }
        jvmArgs("-Xcheck:jni", "-Dfile.encoding=UTF-8")
        if (runtimeHome != null && file("$runtimeHome/release").readText().contains("JAVA_VERSION=\"25")) {
            jvmArgs("--enable-native-access=ALL-UNNAMED", "--sun-misc-unsafe-memory-access=allow")
        }
        args(arguments)
    }
}
integrationTask("smokeTest", "net.janrupf.ujr.example.glfw.GLFWExample",
    listOf("--cpu", "--smoke-test", layout.buildDirectory.file("verification/smoke.png").get().asFile.absolutePath))
integrationTask("gpuSmokeTest", "net.janrupf.ujr.example.glfw.GLFWExample",
    listOf("--gpu", "--smoke-test", layout.buildDirectory.file("verification/gpu-smoke.png").get().asFile.absolutePath))
integrationTask("gpuFailureTest", "net.janrupf.ujr.example.glfw.GPUFailureTest", emptyList())
