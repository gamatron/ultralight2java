val p = project

plugins {
    `kotlin-dsl`
    kotlin("plugin.serialization") version "2.2.0"
}

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.12.2")
    implementation("net.sf.sevenzipjbinding:sevenzipjbinding:23.01-2.2")
    implementation("net.sf.sevenzipjbinding:sevenzipjbinding-all-platforms:23.01-2.2")
    testImplementation("org.apache.commons:commons-compress:1.27.1")
    testImplementation("org.tukaani:xz:1.10")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
}

tasks.test {
    useJUnitPlatform()
    val temporaryDirectory = layout.buildDirectory.dir("tmp/test-runtime").get().asFile
    systemProperty("java.io.tmpdir", temporaryDirectory.absolutePath)
    doFirst { temporaryDirectory.mkdirs() }
}
