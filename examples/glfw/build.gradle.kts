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
    mainClass.set("net.gamatron.ujr.example.glfw.GLFWExample")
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
    implementation(project(":modules:ultralight-java-core"))
    runtimeOnly(project(":modules:ultralight-java-platform-jni"))

    // LWJGL
    implementation(platform("org.lwjgl:lwjgl-bom:3.4.2"))

    implementation(lwjglDep())
    runtimeOnly(lwjglNativeDep())
    implementation(lwjglDep("glfw"))
    runtimeOnly(lwjglNativeDep("glfw"))
    implementation(lwjglDep("opengl"))
    runtimeOnly(lwjglNativeDep("opengl"))

    // Only used in the example, not required for Ultralight Java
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

val sdkRoot = rootProject.file(project.findProperty("ujr.sdkDir") ?: "sdk")
val generatedShaders = sdkRoot.resolve("shaders/generated/temp")
val extractedShaders = layout.buildDirectory.dir("generated/ultralight-shaders")
val extractShaders = tasks.register("extractUltralightShaders") {
    inputs.files(fileTree(sdkRoot.resolve("shaders/glsl")) { include("shader_*.h") })
    outputs.dir(extractedShaders)
    doLast {
        val outputDir = extractedShaders.get().asFile
        outputDir.mkdirs()
        fileTree(sdkRoot.resolve("shaders/glsl")) {
            include("shader_*.h")
        }.forEach { header ->
            val literals = Regex("R\"\\((.*?)\\)\"", setOf(RegexOption.DOT_MATCHES_ALL))
                .findAll(header.readText())
                .map { it.groupValues[1] }
                .toList()
            check(literals.isNotEmpty()) { "No GLSL raw string found in $header" }
            outputDir.resolve(header.nameWithoutExtension + ".glsl")
                .writeText(literals.joinToString(""))
        }
    }
}

tasks.named<ProcessResources>("processResources") {
    if (generatedShaders.isDirectory) {
        from(generatedShaders) {
            include("*.glsl")
            into("ultralight-shaders")
        }
    } else {
        dependsOn(extractShaders)
        from(extractedShaders) {
            include("*.glsl")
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
integrationTask("smokeTest", "net.gamatron.ujr.example.glfw.GLFWExample",
    listOf("--cpu", "--smoke-test", rootProject.file("log/smoke.png").absolutePath))
integrationTask("gpuSmokeTest", "net.gamatron.ujr.example.glfw.GLFWExample",
    listOf("--gpu", "--smoke-test", rootProject.file("log/gpu-smoke.png").absolutePath))
integrationTask("gpuFailureTest", "net.gamatron.ujr.example.glfw.GPUFailureTest", emptyList())
