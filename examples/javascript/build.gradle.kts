import org.apache.tools.ant.taskdefs.condition.Os

plugins {
    id("application")
}

repositories {
    mavenCentral()
}

application {
    mainClass.set("net.gamatron.ujr.example.javascript.JavaScriptExample")
    applicationDefaultJvmArgs = listOf("-Xcheck:jni")

    if (Os.isFamily(Os.FAMILY_MAC)) {
        applicationDefaultJvmArgs += listOf("-XstartOnFirstThread")
    }
}

dependencies {
    implementation(project(":modules:ultralight-java-core"))
    runtimeOnly(project(":modules:ultralight-java-platform-jni"))

    // Only used in the example, not required for Ultralight Java
    implementation(platform("org.apache.logging.log4j:log4j-core:2.20.0"))
    implementation("org.apache.logging.log4j:log4j-api")
    runtimeOnly("org.apache.logging.log4j:log4j-core")
}

tasks.register<JavaExec>("pageScriptExample") {
    group = "verification"
    description = "Run SDK 2 page JavaScript handles and DOM interoperability"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set(application.mainClass)
    jvmArgs(application.applicationDefaultJvmArgs)
    args("--page")
}
