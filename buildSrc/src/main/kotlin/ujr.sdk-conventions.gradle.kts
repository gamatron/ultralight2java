import java.util.Properties

val manifest = Properties().apply {
    rootProject.file("gradle/ultralight-sdk.properties").inputStream().use { load(it) }
}
val platform = SdkPackages.hostPlatform()
val sdkVersion = manifest.getProperty("version")
val customDirectory = providers.gradleProperty("ujr.sdkDir").orNull
val sdk = UltralightSdk(
    customDirectory?.let { rootProject.file(it) }
        ?: rootProject.file(".gradle-user-home/ultralight-sdk/$sdkVersion/$platform"),
    platform, sdkVersion
)
extensions.add("ultralightSdk", sdk)
tasks.register("prepareUltralightSdk") {
    group = "build setup"
    description = "Download and verify the pinned Free SDK, or validate ujr.sdkDir"
    doLast {
        if (customDirectory != null) SdkPackages.validate(sdk.directory, platform, sdkVersion)
        else SdkPackages.prepare(sdk, manifest.getProperty(platform), gradle.startParameter.isOffline)
    }
}
