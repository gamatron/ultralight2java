package net.gamatron.ujr.platform.jni;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Validation deliberately happens before any SDK library is loaded into the process. */
final class ExternalSdk {
    static final String VERSION = "2.0.0-beta.2";
    static final List<String> LIBRARIES = List.of("UltralightCore", "WebCore", "Ultralight", "AppCore");

    static void validate(Path root) throws IOException {
        require(root.resolve("VERSION.txt"));
        String version = Files.readString(root.resolve("VERSION.txt")).trim();
        if (!VERSION.equals(version)) {
            throw new IOException("Expected Ultralight " + VERSION + ", found " + version + " in " + root);
        }
        for (String library : LIBRARIES) require(root.resolve("bin").resolve(System.mapLibraryName(library)));
        require(root.resolve("resources/icudt67l.dat"));
        require(root.resolve("resources/cacert.pem"));
    }

    private static void require(Path file) throws IOException {
        if (!Files.isRegularFile(file)) throw new IOException("Missing Ultralight runtime file: " + file
                + ". Supply the matching SDK runtime and set ujr.ultralightDir or CommonPlatformOptions.ultralightDirectory().");
    }
}
