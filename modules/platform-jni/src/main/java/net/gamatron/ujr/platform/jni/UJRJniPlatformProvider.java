package net.gamatron.ujr.platform.jni;

import net.gamatron.ujr.core.platform.InvalidPlatformEnvironmentException;
import net.gamatron.ujr.core.platform.PlatformFeatures;
import net.gamatron.ujr.core.platform.abstraction.*;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSClassFactory;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContextGroupFactory;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSGlobalContextFactory;
import net.gamatron.ujr.core.platform.option.PlatformEnvironmentOptionContainer;
import net.gamatron.ujr.core.platform.option.std.CommonPlatformOptions;
import net.gamatron.ujr.core.platform.provider.PlatformEnvironmentProvider;
import net.gamatron.ujr.platform.jni.bundled.BundledResources;
import net.gamatron.ujr.platform.jni.bundled.HashedResource;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;
import net.gamatron.ujr.platform.jni.impl.*;
import net.gamatron.ujr.platform.jni.impl.javascript.JNIJSCJSClassFactory;
import net.gamatron.ujr.platform.jni.impl.javascript.JNIJSCJSContextGroupFactory;
import net.gamatron.ujr.platform.jni.impl.javascript.JNIJSCJSGlobalContextFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import java.util.stream.Stream;

/**
 * The JNI platform provider.
 * <p>
 * This provider is responsible for loading the JNI based Ultralight library and providing the JNI
 * Ultralight API.
 */
public class UJRJniPlatformProvider implements PlatformEnvironmentProvider {
    private final CommonPlatformOptions commonPlatformOptions;
    private final BundledResources bundledResources;
    private Path nativeExtractionDirectory;
    private boolean ownsExtractionDirectory;

    UJRJniPlatformProvider(PlatformEnvironmentOptionContainer options) {
        this.commonPlatformOptions = options.require(CommonPlatformOptions.class); // Always present
        this.bundledResources = new BundledResources();
    }

    @Override
    public boolean supportsThisEnvironment() {
        return bundledResources.supports(this.commonPlatformOptions.platformIdentification());
    }

    @Override
    public void performLoading() throws InvalidPlatformEnvironmentException {
        List<HashedResource> natives = bundledResources.getForPlatform(this.commonPlatformOptions.platformIdentification());

        final Path nativesDir;
        try {
            ExternalSdk.validate(commonPlatformOptions.ultralightDirectory());
            nativesDir = prepareNativeDirectory(natives);
            nativeExtractionDirectory = nativesDir;
        } catch (IOException e) {
            throw new InvalidPlatformEnvironmentException("Failed to prepare native libraries: " + e.getMessage(), e);
        }

        // Specific load order
        List<String> librariesToLoad = Arrays.asList(
                "UltralightCore", // Core library, no dependencies
                "glib-2.0", "glib-2.0-0", // GLib, no dependencies
                "gobject-2.0", "gobject-2.0-0",// GObject, depends on GLib
                "gmodule-2.0", "gmodule-2.0-0", // GModule, depends on GLib
                "gthread-2.0", "gthread-2.0-0", // GThread, depends on GLib
                "gio-2.0", "gio-2.0-0", // GIO, depends on GLib, GObject and GModule
                "gstreamer-full-1.0", "gstreamer-full-1.0-0", // GStreamer, depends on GLib
                "WebCore", // WebCore, depends on all previous libraries
                "Ultralight", // Main library, depends on all previous libraries
                "AppCore", // AppCore, depends on all previous libraries
                "ultralight-java" // JNI library, depends on all previous libraries
        );

        // And finally: load the libraries
        for (String library : librariesToLoad) {
            String mappedName = System.mapLibraryName(library);
            Path libraryPath = library.equals("ultralight-java") ? nativesDir.resolve(mappedName)
                    : commonPlatformOptions.ultralightDirectory().resolve("bin").resolve(mappedName);

            // Some files don't exist on all platforms, so we need to check for their existence
            if (Files.exists(libraryPath)) {
                try {
                    System.load(libraryPath.toAbsolutePath().toString());
                } catch (Throwable e) {
                    if (ownsExtractionDirectory) cleanupDirectory(nativesDir);
                    throw new InvalidPlatformEnvironmentException("Failed to load native library " + libraryPath, e);
                }
            } else if (library.equals("ultralight-java")) {
                throw new InvalidPlatformEnvironmentException("Missing JNI library: " + libraryPath);
            }
        }
    }

    @Override
    public <T> T tryProvideApi(Class<T> interfaceClass) {
        if (interfaceClass == UlPlatformProvider.class) {
            return interfaceClass.cast(new JNIUlPlatformProvider());
        } else if (interfaceClass == UlResourceProvider.class) {
            return interfaceClass.cast(new JNIUlResourceProvider(
                    this.commonPlatformOptions.ultralightDirectory().resolve("resources")
            ));
        } else if (interfaceClass == UlKeyboard.class) {
            return interfaceClass.cast(new JNIUlKeyboard());
        } else if (interfaceClass == UlBitmapSurfaceFactoryProvider.class) {
            return interfaceClass.cast(new JNIUlBitmapSurfaceFactoryProvider());
        } else if (interfaceClass == UlBitmapFactory.class) {
            return interfaceClass.cast(new JNIUlBitmapFactory());
        } else if (interfaceClass == JSCJSContextGroupFactory.class) {
            return interfaceClass.cast(new JNIJSCJSContextGroupFactory());
        } else if (interfaceClass == JSCJSGlobalContextFactory.class) {
            return interfaceClass.cast(new JNIJSCJSGlobalContextFactory());
        } else if (interfaceClass == JSCJSClassFactory.class) {
            return interfaceClass.cast(new JNIJSCJSClassFactory());
        } else {
            return null;
        }
    }

    @Override
    public void cleanup() {
        ObjectCollector.collectAll();

        if (nativeExtractionDirectory == null) return;
        if (ownsExtractionDirectory) cleanupDirectory(nativeExtractionDirectory);
        nativeExtractionDirectory = null;
        ownsExtractionDirectory = false;
    }

    private Path prepareNativeDirectory(List<HashedResource> natives) throws IOException {
        Path root = this.commonPlatformOptions.temporaryDirectory();
        Files.createDirectories(root);
        String directoryName = "ujr-natives-" + resourceSetHash(natives);
        Path target = root.resolve(directoryName);
        if (Files.isDirectory(target)) {
            ownsExtractionDirectory = false;
            registerDeleteOnExit(target);
            return target;
        }

        Path staging = Files.createTempDirectory(root, "." + directoryName + "-");
        try {
            extractLibraries(natives, staging);
            try {
                Files.move(staging, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                try {
                    Files.move(staging, target);
                } catch (FileAlreadyExistsException race) {
                    cleanupDirectory(staging);
                    ownsExtractionDirectory = false;
                    registerDeleteOnExit(target);
                    return target;
                }
            } catch (FileAlreadyExistsException e) {
                cleanupDirectory(staging);
                ownsExtractionDirectory = false;
                registerDeleteOnExit(target);
                return target;
            }
            ownsExtractionDirectory = true;
            registerDeleteOnExit(target);
            return target;
        } catch (IOException | RuntimeException e) {
            cleanupDirectory(staging);
            throw e;
        }
    }

    private void extractLibraries(List<HashedResource> natives, Path directory) throws IOException {
        boolean useSymlinks = this.commonPlatformOptions.platformIdentification()
                .supportsFeature(PlatformFeatures.SYMBOLIC_LINKS);
        for (HashedResource nat : natives) {
            if (!nat.type().equals("library")) continue;
            if (useSymlinks) {
                Path content = directory.resolve(nat.hash());
                try (InputStream in = nat.bundledLocation().toURL().openStream()) {
                    Files.copy(in, content, StandardCopyOption.REPLACE_EXISTING);
                }
                for (String name : nat.names()) {
                    Files.createSymbolicLink(directory.resolve(name), content.getFileName());
                }
            } else {
                byte[] content;
                try (InputStream in = nat.bundledLocation().toURL().openStream()) {
                    content = in.readAllBytes();
                }
                for (String name : nat.names()) Files.write(directory.resolve(name), content);
            }
        }
    }

    private static String resourceSetHash(List<HashedResource> natives) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            ArrayList<String> descriptors = new ArrayList<>();
            for (HashedResource resource : natives) {
                if (resource.type().equals("library")) {
                    descriptors.add(resource.hash() + ":" + String.join(",", resource.names()));
                }
            }
            Collections.sort(descriptors);
            for (String descriptor : descriptors) digest.update(descriptor.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (byte value : digest.digest()) result.append(String.format("%02x", value));
            return result.substring(0, 24);
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError("SHA-256 is required by the Java platform", e);
        }
    }

    private static void registerDeleteOnExit(Path directory) {
        directory.toFile().deleteOnExit();
        try (Stream<Path> files = Files.walk(directory)) {
            files.filter(path -> !path.equals(directory)).forEach(path -> path.toFile().deleteOnExit());
        } catch (IOException ignored) {
            // Best-effort fallback for loaded Windows DLLs.
        }
    }

    private static void cleanupDirectory(Path directory) {
        if (directory == null || !Files.exists(directory)) return;
        try (Stream<Path> files = Files.walk(directory)) {
            files.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException e) {
                    path.toFile().deleteOnExit();
                }
            });
        } catch (IOException e) {
            directory.toFile().deleteOnExit();
        }
    }
}
