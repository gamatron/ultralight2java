package net.gamatron.ujr.platform.jni;

import net.gamatron.ujr.core.platform.option.std.CommonPlatformOptions;
import net.gamatron.ujr.platform.jni.impl.JNIUlResourceProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ExternalSdkTest {
    @TempDir Path directory;

    @Test void validatesBeforeLoadingAndNamesMissingFiles() throws IOException {
        Path root = directory.resolve("SDK with spaces");
        Files.createDirectories(root.resolve("bin"));
        Files.createDirectories(root.resolve("resources"));
        Files.writeString(root.resolve("VERSION.txt"), ExternalSdk.VERSION);
        for (String name : ExternalSdk.LIBRARIES) Files.write(root.resolve("bin").resolve(System.mapLibraryName(name)), new byte[0]);
        Files.write(root.resolve("resources/icudt67l.dat"), new byte[0]);
        IOException missing = assertThrows(IOException.class, () -> ExternalSdk.validate(root));
        assertTrue(missing.getMessage().contains(root.resolve("resources/cacert.pem").toString()));
        Files.write(root.resolve("resources/cacert.pem"), new byte[0]);
        ExternalSdk.validate(root);
        Files.writeString(root.resolve("VERSION.txt"), "1.4.0");
        assertTrue(assertThrows(IOException.class, () -> ExternalSdk.validate(root)).getMessage().contains("1.4.0"));
    }

    @Test void resourceUrisReferToExternalFiles() throws IOException {
        Path resources = Files.createDirectories(directory.resolve("resources"));
        Path certificate = Files.writeString(resources.resolve("cacert.pem"), "certificate");
        JNIUlResourceProvider provider = new JNIUlResourceProvider(resources);
        assertEquals(certificate.toUri(), provider.getResource("cacert.pem"));
        assertNull(provider.getResource("absent"));
        assertNull(provider.getResource("../VERSION.txt"));
    }

    @Test void directorySelectionUsesExplicitThenPropertyThenDefault() {
        String previous = System.getProperty("ujr.ultralightDir");
        try {
            System.clearProperty("ujr.ultralightDir");
            CommonPlatformOptions defaults = new CommonPlatformOptions();
            defaults.prepare();
            assertEquals(Path.of("ultralight").toAbsolutePath().normalize(), defaults.ultralightDirectory());
            System.setProperty("ujr.ultralightDir", directory.toString());
            CommonPlatformOptions property = new CommonPlatformOptions();
            property.prepare();
            assertEquals(directory, property.ultralightDirectory());
            CommonPlatformOptions explicit = new CommonPlatformOptions().ultralightDirectory(directory.resolve("explicit"));
            explicit.prepare();
            assertEquals(directory.resolve("explicit"), explicit.ultralightDirectory());
        } finally {
            if (previous == null) System.clearProperty("ujr.ultralightDir");
            else System.setProperty("ujr.ultralightDir", previous);
        }
    }
}
