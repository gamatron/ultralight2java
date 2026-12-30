rootProject.name = "ultralight-java-with-sdk"

fun addExample(name: String) {
    val projName = ":examples:${name}"

    include(projName)
    project(projName).apply {
        this.name = "ultralight-java-example-${name}"
    }
}

fun addModule(name: String) {
    val projName = ":modules:ultralight-java-${name}"

    include(projName)
    project(projName).apply {
        projectDir = file("modules/${name}")
        this.name = "ultralight-java-${name}"
    }
}

addExample("glfw")
addExample("javascript")
addExample("png")

addModule("core")
addModule("native-ap")
addModule("platform-jni")

// Keep the existing Java 21 build independent of the optional JDK 25 toolchain.
if (JavaVersion.current().isCompatibleWith(JavaVersion.VERSION_25) || providers.gradleProperty("ujr.ffm").isPresent) {
    addModule("platform-ffm")
}
