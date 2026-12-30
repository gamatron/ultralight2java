plugins {
    id("java-library")
    id("ujr.publish-conventions")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

repositories { mavenCentral() }

dependencies {
    api(project(":modules:ultralight-java-core"))
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.12.2")
}

// ServiceLoader may inspect both JARs on a Java 17 classpath. Only the small discovery
// class must be readable there. The implementation is linked lazily on JDK 25.
val service = sourceSets.create("service") {
    compileClasspath += sourceSets.main.get().output.classesDirs + configurations.compileClasspath.get()
}
tasks.named<JavaCompile>(service.compileJavaTaskName) { options.release.set(17) }
tasks.jar { from(service.output) }
tasks.named<Jar>("sourcesJar") { from(service.allSource) }
tasks.javadoc { source(service.allJava) }

sourceSets.test {
    java.srcDir("../backend-tests")
    runtimeClasspath += service.output
}

tasks.test {
    useJUnitPlatform()
    forkEvery = 1L
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    val runtime = providers.gradleProperty("ujr.runtimeDir").orNull
    if (runtime == null) dependsOn(rootProject.tasks.named("prepareUltralightSdk"))
    systemProperty("ujr.ultralightDir", runtime?.let { rootProject.file(it).absolutePath }
        ?: rootProject.extensions.getByType(UltralightSdk::class.java).directory.absolutePath)
}
