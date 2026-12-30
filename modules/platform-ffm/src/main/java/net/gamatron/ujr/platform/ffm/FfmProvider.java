package net.gamatron.ujr.platform.ffm;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import net.gamatron.ujr.core.platform.InvalidPlatformEnvironmentException;
import net.gamatron.ujr.core.platform.provider.PlatformEnvironmentProvider;
import net.gamatron.ujr.core.platform.abstraction.*;

final class FfmProvider implements PlatformEnvironmentProvider {
    private final Path root;
    private Platform platform;

    FfmProvider(Path root) { this.root = root; }

    static PlatformEnvironmentProvider create(Path root) { return new FfmProvider(root); }
    @Override public boolean supportsThisEnvironment() { return true; }

    @Override public void performLoading() {
        try {
            if (!Files.readString(root.resolve("VERSION.txt")).trim().equals("2.0.0-beta.2"))
                throw new IOException("Expected Ultralight 2.0.0-beta.2");
            var libraries = List.of("UltralightCore", "WebCore", "Ultralight", "AppCore").stream()
                    .map(name -> root.resolve("bin").resolve(System.mapLibraryName(name))).toList();
            for (var file : libraries) require(file);
            require(root.resolve("resources/icudt67l.dat"));
            require(root.resolve("resources/cacert.pem"));
            for (var file : libraries) System.load(file.toString());
            platform = new Platform();
        } catch (IOException | LinkageError e) {
            throw new InvalidPlatformEnvironmentException("Cannot load Ultralight SDK at " + root, e);
        }
    }

    private static void require(Path path) throws IOException {
        if (!Files.isRegularFile(path)) throw new NoSuchFileException(path.toString());
    }

    @Override public <T> T tryProvideApi(Class<T> type) {
        if (type == UlPlatformProvider.class) return type.cast((UlPlatformProvider) () -> platform);
        if (type == UlKeyboard.class) return type.cast(new UlKeyboard() {
            @Override public String keyIdentifierFromVirtualKeyCode(int code) {
                var text = Native.owned(Native.ptr("ulGetKeyIdentifierFromVirtualKeyCode", code));
                return text.isEmpty() ? null : text;
            }
            @Override public String keyFromVirtualKeyCode(int code, boolean shift) {
                var text = Native.owned(Native.ptr("ulGetKeyFromVirtualKeyCode", code, shift));
                return text.isEmpty() ? null : text;
            }
        });
        if (type == UlResourceProvider.class) return type.cast((UlResourceProvider) path -> {
            Path resources = root.resolve("resources");
            Path file = resources.resolve(path).normalize();
            return file.startsWith(resources) && Files.isRegularFile(file) ? file.toUri() : null;
        });
        return null;
    }

    @Override public void cleanup() { platform.close(); }
}
