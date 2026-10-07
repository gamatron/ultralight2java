group = "net.gamatron"
version = determineProjectVersion()

fun gitCommand(vararg arguments: String): Pair<Int, String> {
    val output = providers.exec {
        commandLine("git", "-c", "safe.directory=${rootDir.invariantSeparatorsPath}", *arguments)
        isIgnoreExitValue = true
    }

    return output.result.get().exitValue to output.standardOutput.asText.get()
}

fun determineProjectVersion(): String {
    // Attempt to read the version from the project properties
    val propertyVersion = providers.gradleProperty("ujr.version").orNull
    if (!propertyVersion.isNullOrEmpty()) {
        return propertyVersion
    }

    // Else attempt to read the version from the commit hash
    try {
        val (revExitValue, revOutput) = gitCommand("rev-parse", "--short=16", "HEAD")

        if (revExitValue == 0) {
            val (diffExitValue, diffOutput) = gitCommand("diff", "--stat")

            val isDirty = diffExitValue != 0 || diffOutput.trim().isNotEmpty()

            return "0.0.0${if (isDirty) "-DIRTY" else ""}-${revOutput.trim()}"
        }
    } catch (e: Exception) {
        logger.warn("Failed to determine project version from git commit hash", e)
    }

    return "0.0.0-UNKNOWN"
}

subprojects {
    plugins.withId("java") {
        extensions.getByType(JavaPluginExtension::class.java).apply {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17

            withJavadocJar()
            withSourcesJar()
        }

        tasks.withType(JavaCompile::class.java) {
            options.encoding = "UTF-8"
        }

        tasks.withType(JavaExec::class.java).configureEach {
            providers.gradleProperty("ujr.runtimeJavaHome").orNull?.let { home ->
                setExecutable(file("$home/bin/java${if (System.getProperty("os.name").startsWith("Windows")) ".exe" else ""}").absolutePath)
                jvmArgs("--enable-native-access=ALL-UNNAMED", "--sun-misc-unsafe-memory-access=allow")
            }
        }

        tasks.named<Javadoc>("javadoc") {
            (options as StandardJavadocDocletOptions).addBooleanOption("Xdoclint:-missing", true)
        }
    }

    group = rootProject.group
    version = rootProject.version
}
