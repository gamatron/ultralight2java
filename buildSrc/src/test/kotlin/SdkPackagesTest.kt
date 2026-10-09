import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class SdkPackagesTest {
    @TempDir lateinit var directory: File

    @Test fun checksumRejectsCorruption() {
        val archive = directory.resolve("archive").apply { writeText("original") }
        val checksum = SdkPackages.sha256(archive)
        SdkPackages.verifyArchive(archive, checksum)
        archive.writeText("corrupt")
        assertThrows(IllegalStateException::class.java) { SdkPackages.verifyArchive(archive, checksum) }
    }

    @Test fun validatesCompleteCacheOfflineAndRejectsMissingFiles() {
        val root = directory.resolve("SDK with spaces")
        val sdk = UltralightSdk(root, "windows-x64", "2.0.0-beta.2")
        val required = listOf("VERSION.txt", "include/Ultralight/Ultralight.h", "include/Ultralight/ConsoleMessage.h",
            "resources/icudt67l.dat", "resources/cacert.pem", "license/LICENSE.txt", "license/EULA.txt", "license/NOTICES.md") +
            listOf("AppCore", "Ultralight", "UltralightCore", "WebCore").flatMap { listOf("bin/$it.dll", "lib/$it.lib") }
        required.forEach { root.resolve(it).apply { parentFile.mkdirs(); writeText("") } }
        root.resolve("VERSION.txt").writeText(sdk.version)
        root.resolve(".ujr-sha256").writeText("checksum")
        SdkPackages.prepare(sdk, "checksum", true)
        root.resolve("bin/WebCore.dll").delete()
        assertTrue(assertThrows(IllegalStateException::class.java) { SdkPackages.prepare(sdk, "checksum", true) }.message!!.contains("not cached"))
        assertThrows(IllegalStateException::class.java) { SdkPackages.validate(root, sdk.platform, sdk.version) }
    }

    @Test fun extracts7zAndRejectsTraversalAndBrokenArchive() {
        val content = directory.resolve("content").apply { writeText("SDK fixture") }
        val archive = directory.resolve("sdk.7z")
        SevenZOutputFile(archive).use {
            it.putArchiveEntry(it.createArchiveEntry(content, "sdk/VERSION.txt"))
            it.write(content.readBytes()); it.closeArchiveEntry()
        }
        val output = directory.resolve("extracted")
        SdkPackages.extract(archive, output)
        assertEquals("SDK fixture", output.resolve("sdk/VERSION.txt").readText())
        SevenZOutputFile(archive).use {
            it.putArchiveEntry(it.createArchiveEntry(content, "../escape"))
            it.write(content.readBytes()); it.closeArchiveEntry()
        }
        assertThrows(IllegalStateException::class.java) { SdkPackages.extract(archive, output) }
        archive.writeText("truncated archive")
        assertThrows(net.sf.sevenzipjbinding.SevenZipException::class.java) { SdkPackages.extract(archive, output) }
    }
}
