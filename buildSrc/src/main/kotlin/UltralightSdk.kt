import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import net.sf.sevenzipjbinding.*
import net.sf.sevenzipjbinding.impl.RandomAccessFileInStream
import org.gradle.api.GradleException
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.Duration

/** One platform-specific SDK, shared by native compilation, examples and tests. */
class UltralightSdk(val directory: File, val platform: String, val version: String)

object SdkPackages {
    fun hostPlatform(): String {
        val os = System.getProperty("os.name").lowercase()
        val arch = System.getProperty("os.arch").lowercase()
        return when {
            os.startsWith("windows") && arch in listOf("amd64", "x86_64") -> "windows-x64"
            os.startsWith("linux") && arch in listOf("amd64", "x86_64") -> "linux-x64"
            os.startsWith("mac") && arch in listOf("aarch64", "arm64") -> "macos-arm64"
            else -> throw GradleException("Unsupported Ultralight SDK target: $os/$arch")
        }
    }

    fun validate(root: File, platform: String, version: String) {
        val libraries = listOf("AppCore", "Ultralight", "UltralightCore", "WebCore")
        val required = mutableListOf("VERSION.txt", "include/Ultralight/Ultralight.h",
            "include/Ultralight/ConsoleMessage.h", "resources/icudt67l.dat", "resources/cacert.pem",
            "license/LICENSE.txt", "license/EULA.txt", "license/NOTICES.md")
        libraries.forEach {
            required += when (platform) {
                "windows-x64" -> "bin/$it.dll"
                "macos-arm64" -> "bin/lib$it.dylib"
                else -> "bin/lib$it.so"
            }
            if (platform == "windows-x64") required += "lib/$it.lib"
        }
        required.forEach { check(root.resolve(it).isFile) { "Incomplete Ultralight SDK: missing ${root.resolve(it)}" } }
        val actual = root.resolve("VERSION.txt").readText().trim()
        check(actual == version) { "Expected Ultralight $version, found $actual in $root" }
    }

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(65536)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun extract(archive: File, destination: File) {
        val root = destination.toPath().toAbsolutePath().normalize()
        java.io.RandomAccessFile(archive, "r").use { input ->
            SevenZip.openInArchive(ArchiveFormat.SEVEN_ZIP, RandomAccessFileInStream(input)).use { sevenZ ->
                // Validate all names before starting extraction; process solid blocks only once.
                val targets = (0 until sevenZ.numberOfItems).map { index ->
                    val name = sevenZ.getProperty(index, PropID.PATH).toString()
                    root.resolve(name).normalize().also { check(it.startsWith(root)) { "Unsafe SDK archive entry: $name" } }
                }
                var output: java.io.OutputStream? = null
                try {
                    sevenZ.extract(null, false, object : IArchiveExtractCallback {
                        override fun getStream(index: Int, mode: ExtractAskMode): ISequentialOutStream? {
                            if (mode != ExtractAskMode.EXTRACT) return null
                            val target = targets[index]
                            if (sevenZ.getProperty(index, PropID.IS_FOLDER) == true) {
                                Files.createDirectories(target)
                                return null
                            }
                            Files.createDirectories(target.parent)
                            output = Files.newOutputStream(target)
                            return ISequentialOutStream { data -> output!!.write(data); data.size }
                        }
                        override fun prepareOperation(mode: ExtractAskMode) { }
                        override fun setOperationResult(result: ExtractOperationResult) {
                            output?.close(); output = null
                            check(result == ExtractOperationResult.OK) { "SDK archive extraction failed: $result" }
                        }
                        override fun setTotal(total: Long) { }
                        override fun setCompleted(complete: Long) { }
                    })
                } finally { output?.close() }
            }
        }
    }

    fun verifyArchive(archive: File, expectedHash: String) {
        check(sha256(archive) == expectedHash) { "SDK archive SHA-256 mismatch" }
    }

    fun prepare(sdk: UltralightSdk, expectedHash: String, offline: Boolean) {
        val root = sdk.directory
        val marker = root.resolve(".ujr-sha256")
        if (marker.isFile && marker.readText().trim() == expectedHash) {
            try { validate(root, sdk.platform, sdk.version); return } catch (_: IllegalStateException) { }
        }
        check(!offline) { "Ultralight ${sdk.version} (${sdk.platform}) is not cached at $root. Run prepareUltralightSdk online or supply -Pujr.sdkDir=<SDK>." }
        root.parentFile.mkdirs()
        // Serialize parallel builds sharing this project cache.
        java.io.RandomAccessFile(root.parentFile.resolve("${sdk.platform}.lock"), "rw").use { lockFile ->
            lockFile.channel.lock().use {
                if (marker.isFile && marker.readText().trim() == expectedHash) {
                    try { validate(root, sdk.platform, sdk.version); return } catch (_: IllegalStateException) { }
                }
                val staging = Files.createTempDirectory(root.parentFile.toPath(), ".sdk-").toFile()
                try {
                    val client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
                        .connectTimeout(Duration.ofSeconds(30)).build()
                    val endpoint = "https://ultralig.ht/api/v1/sdk/download?platform=${sdk.platform}&version=${sdk.version}&edition=free&build=release&format=json"
                    val metadata = client.send(HttpRequest.newBuilder(URI(endpoint)).timeout(Duration.ofMinutes(2)).GET().build(), HttpResponse.BodyHandlers.ofString())
                    check(metadata.statusCode() == 200) { "SDK metadata request failed: HTTP ${metadata.statusCode()} ($endpoint)" }
                    val info = Json.parseToJsonElement(metadata.body()).jsonObject
                    check(info["sha256"]?.jsonPrimitive?.content == expectedHash) { "SDK endpoint checksum differs from the pinned manifest" }
                    check(info["version"]?.jsonPrimitive?.content == sdk.version && info["platform"]?.jsonPrimitive?.content == sdk.platform) { "SDK endpoint returned a different version or platform" }
                    val archive = staging.resolve("sdk.7z")
                    val response = client.send(HttpRequest.newBuilder(URI(info.getValue("url").jsonPrimitive.content)).timeout(Duration.ofMinutes(15)).GET().build(), HttpResponse.BodyHandlers.ofFile(archive.toPath()))
                    check(response.statusCode() == 200) { "SDK download failed: HTTP ${response.statusCode()}" }
                    verifyArchive(archive, expectedHash)
                    val unpacked = staging.resolve("unpacked")
                    extract(archive, unpacked)
                    val roots = unpacked.walkTopDown().filter { it.name == "VERSION.txt" }.map { it.parentFile }.toList()
                    check(roots.size == 1) { "SDK archive must contain exactly one VERSION.txt" }
                    val extracted = roots.single()
                    validate(extracted, sdk.platform, sdk.version)
                    extracted.resolve(".ujr-sha256").writeText(expectedHash)
                    if (root.exists()) root.deleteRecursively()
                    Files.move(extracted.toPath(), root.toPath(), StandardCopyOption.ATOMIC_MOVE)
                } finally { staging.deleteRecursively() }
            }
        }
    }
}
