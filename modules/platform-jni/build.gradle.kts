import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.security.MessageDigest
import kotlin.io.path.isDirectory

plugins {
    id("java-library")
    id("ujr.publish-conventions")
}

repositories {
    mavenCentral()
}

tasks.named<Javadoc>("javadoc") {
    classpath = files(
        sourceSets.main.get().output,
        configurations["compileClasspath"],
        project(":modules:ultralight-java-core").tasks.named<Jar>("jar"),
    )
}

/**
 * Finds a program on the system.
 */
fun findProgram(program: String): Path {
    val programEnvName = program.uppercase().replace('-', '_')
    val programEnv = System.getenv(programEnvName)

    if (programEnv != null && programEnv.isNotEmpty()) {
        // Overwritten by user
        logger.debug("Using $program from $programEnvName environment variable: $programEnv")
        return Paths.get(programEnv)
    }

    val pathEnv = System.getenv("PATH")
    if (pathEnv == null || pathEnv.isEmpty()) {
        logger.debug("PATH environment variable is empty")
        throw IllegalStateException("PATH environment variable is empty")
    }

    // May not be present, typically only on Windows, so fall back to a list with a single, empty string
    val pathExt = System.getenv("PATHEXT")?.split(File.pathSeparator) ?: listOf("")

    for (entry in pathEnv.split(File.pathSeparator)) {
        for (ext in pathExt) {
            val path = Paths.get(entry, "$program$ext")
            if (Files.exists(path)) {
                logger.debug("Found {} at {}", program, path)
                return path
            }
        }
    }

    throw IllegalStateException("Could not find $program in PATH")
}

/**
 * Attempts to find CMake on the system.
 */
fun findCMake(): Path = findProgram("cmake")

/**
 * Calculates the hash of a file.
 */
fun calculateFileHash(file: Path): ByteArray = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file))

dependencies {
    compileOnlyApi(project(":modules:ultralight-java-core"))
    annotationProcessor(project(":modules:ultralight-java-native-ap"))
    testImplementation(project(":modules:ultralight-java-core"))
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.12.2")
}

tasks.test {
    useJUnitPlatform()
    testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    dependsOn(rootProject.tasks.named("prepareUltralightSdk"))
    systemProperty("ujr.ultralightDir", rootProject.extensions.getByType(UltralightSdk::class.java).directory.absolutePath)
    jvmArgs("-Xcheck:jni")
    providers.gradleProperty("ujr.runtimeJavaHome").orNull?.let { runtimeHome ->
        executable = file("$runtimeHome/bin/" + if (System.getProperty("os.name").startsWith("Windows")) "java.exe" else "java").absolutePath
        if (file("$runtimeHome/release").readText().contains("JAVA_VERSION=\"25")) {
            jvmArgs("--enable-native-access=ALL-UNNAMED", "--sun-misc-unsafe-memory-access=allow")
        }
    }

    // Ultralight owns process-global native state and cannot be initialized reliably
    // after another test class has shut it down. Isolate native test classes by JVM.
    forkEvery = 1L
}

publishing {
    publications {
        named<MavenPublication>("mavenJava") {
            pom {
                licenses {
                    license {
                        name.set("LicenseRef-Ultralight")
                        url.set("https://github.com/ultralight-ux/Ultralight/blob/master/license/LICENSE.txt")
                        comments.set("Proprietary Ultralight License")
                    }
                }
            }
        }
    }
}

configurations {
    val nativesElements = create("nativesElements") {
        isCanBeResolved = false
        isCanBeConsumed = true

        attributes {
            attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        }
    }

    named("runtimeOnly") {
        extendsFrom(nativesElements)
    }
}

tasks.named<JavaCompile>("compileJava") {
    val minCompilerVersion = JavaVersion.VERSION_17

    if (javaCompiler.get()
            .metadata
            .languageVersion.asInt() < JavaLanguageVersion.of(minCompilerVersion.majorVersion).asInt()
    ) {
        throw GradleException("JDK 17 or newer is required to compile this project")
    }
}

// Sometimes we want to disable the native build, for example when cross-compiling
val prebuiltNativesDir =
    providers.gradleProperty("ujr.prebuiltNativesDir").orNull?.let { file(it) } ?: file(
        layout.buildDirectory.dir("prebuilt-natives").get().asFile
    )
val importPrebuiltNatives = providers.gradleProperty("ujr.importPrebuiltNatives").orNull?.toBoolean() ?: false

tasks.named<Copy>("processResources") {
    // Copy does not remove obsolete files, including when switching to imported JNI builds.
    doFirst { delete(destinationDir.resolve("META-INF/resources/net.gamatron.ujr")) }
}

if (!importPrebuiltNatives) {
    val nativeConfiguration =
        if (providers.gradleProperty("ujr.nativeReleaseBuild").orNull?.toBoolean() == true) "Release" else "Debug"

    // CMake runs only when native outputs are requested.
    val nativeDir = layout.buildDirectory.dir("native").get().asFile.toPath()

    val cmakeRunDir = nativeDir.resolve("cmake")
    val cmake = providers.provider { findCMake().toString() }

    val cmakeSource = file("src/main/c").path
    val cmakeBinaryDir = cmakeRunDir.toString()
    val installDir = nativeDir.resolve("prefix").toString()
    val libsDir = file("$installDir/lib")
    val compactedDir = nativeDir.resolve("compacted")

    val buildNativeTask = tasks.register<Exec>("buildNative") {
        dependsOn("configureNative")
        doFirst { executable = cmake.get() }
        args = listOf(
            "--build", cmakeBinaryDir,
            "--parallel", Runtime.getRuntime().availableProcessors().toString(),
            "--config", nativeConfiguration,
        )
    }

    val installNativeTask = tasks.register<Exec>("installNative") {
        dependsOn(buildNativeTask)

        doFirst { executable = cmake.get() }
        args = listOf(
            "--install", cmakeBinaryDir,
            "--prefix", installDir,
            "--config", nativeConfiguration,
        )
    }

    val compactNativeTask = tasks.register("compactNative") {
        dependsOn(installNativeTask)
        inputs.dir(installDir)
        outputs.dir(compactedDir)

        doFirst {
            delete(compactedDir)
        }

        doLast {
            // Helper class which contains the path of the file and the names of the files with the same hash
            data class FileInformation(val path: Path, val type: String, val names: MutableList<String>)

            val knownFiles = hashMapOf<String, FileInformation>()
            val systemIdent = Files.readAllLines(cmakeRunDir.resolve("ultralight.ident")).first()

            val addFiles = { type: String, dir: File ->
                val dirPath = dir.toPath()

                Files.walk(dirPath).use { paths -> paths.forEach { found ->
                    if (found.isDirectory()) {
                        return@forEach
                    }

                    if (found.fileName.toString() != System.mapLibraryName("ultralight-java")) return@forEach
                    val hash = calculateFileHash(found).joinToString("") { "%02x".format(it) }
                    val knownFile = knownFiles[hash]

                    if (knownFile != null) {
                        // We know a file with the same hash already, add its name to the list
                        knownFile.names.add(dirPath.relativize(found).toString())
                    } else {
                        // New file found, add it to the map
                        knownFiles[hash] = FileInformation(found, type, mutableListOf(dirPath.relativize(found).toString()))
                    }
                } }
            }

            // Only package our JNI shared library, never SDK files.
            addFiles("library", libsDir)

            if (!Files.isDirectory(compactedDir)) {
                Files.createDirectories(compactedDir)
            }

            val metaOut = file("$compactedDir/ultralight-natives.dat").bufferedWriter()

            // Generate a very simple meta information file
            // this text format was chosen, as it does not require any dependencies at runtime to decode
            for ((hash, fileInformation) in knownFiles) {
                // Write the platform, hash and its file names to the meta file
                metaOut.write(systemIdent)
                metaOut.write(" ")
                metaOut.write(fileInformation.type)
                metaOut.write(" ")
                metaOut.write(hash)
                metaOut.write(" ")
                metaOut.write(fileInformation.names.joinToString(","))
                metaOut.write("\n")

                val outFile = compactedDir.resolve(hash)

                // Copy the file to the compacted directory
                Files.copy(fileInformation.path, outFile)
            }

            metaOut.close()
        }
    }

    tasks.named<Copy>("processResources") {
        dependsOn(compactNativeTask)
        from(compactedDir) {
            into("META-INF/resources/net.gamatron.ujr")
        }
    }

    tasks.register<Exec>("configureNative") {
        dependsOn("compileJava", rootProject.tasks.named("prepareUltralightSdk"))
        doFirst {
            val compilation = tasks.named<JavaCompile>("compileJava").get()
            executable = cmake.get()
            args = listOf(
                "-S", cmakeSource, "-B", cmakeBinaryDir,
                "-DUJR_JNI_HEADER_DIR=${compilation.options.headerOutputDirectory.get().asFile.invariantSeparatorsPath}",
                "-DJAVA_HOME=${compilation.javaCompiler.get().metadata.installationPath.asFile.invariantSeparatorsPath}",
                "-DCMAKE_BUILD_TYPE=$nativeConfiguration",
                "-DUJR_SDK_DIR=${rootProject.extensions.getByType(UltralightSdk::class.java).directory.invariantSeparatorsPath}"
            )
        }
    }
    tasks.register<Sync>("exportPrebuiltNatives") {
        dependsOn(compactNativeTask)
        into(providers.provider {
            prebuiltNativesDir.resolve(Files.readAllLines(cmakeRunDir.resolve("ultralight.ident")).first())
        })
        from(compactedDir)
    }
} else {
    val javaComponent = project.components["java"] as AdhocComponentWithVariants

    // Add the jar to the runtime classpath
    javaComponent.addVariantsFromConfiguration(configurations["nativesElements"]) {
        mapToMavenScope("runtime")
    }

    Files.list(prebuiltNativesDir.toPath()).forEach {
        // The directory name is the system identifier
        val systemIdent = it.fileName.toString()

        // Create a jar from all the files in the directory
        val jarTaskForSystem = tasks.register<Jar>("jar-$systemIdent") {
            doFirst {
                val jniName = when (systemIdent) {
                    "win-x64" -> "ultralight-java.dll"
                    "linux-x64" -> "libultralight-java.so"
                    "mac-arm64" -> "libultralight-java.dylib"
                    else -> error("Unsupported JNI classifier: $systemIdent")
                }
                val lines = it.resolve("ultralight-natives.dat").toFile().readLines().filter { line -> line.isNotBlank() }
                check(lines.size == 1) { "Prebuilt $systemIdent must contain only the JNI library; rebuild old SDK-bundled prebuilts" }
                val fields = lines.single().split(" ")
                check(fields.size == 4 && fields[0] == systemIdent && fields[1] == "library" && fields[3] == jniName) {
                    "Invalid JNI-only metadata for $systemIdent"
                }
                check(it.toFile().list()!!.toSet() == setOf("ultralight-natives.dat", fields[2])) {
                    "Unexpected files in prebuilt $systemIdent"
                }
            }
            from(it) {
                into("META-INF/resources/net.gamatron.ujr")
            }

            archiveClassifier.set(systemIdent)
        }
        
        tasks.named("assemble") {
            dependsOn(jarTaskForSystem)
        }

        // The platform-jni tests run from this project and therefore do not
        // resolve the published variants of the project itself. Add the
        // imported natives explicitly so PlatformEnvironment.load() can see
        // the bundled metadata and libraries during tests.
        dependencies {
            add("testRuntimeOnly", files(jarTaskForSystem))
        }

        artifacts {
            add("nativesElements", jarTaskForSystem)
        }
    }
}

sourceSets.test { java.srcDir("../backend-tests") }
