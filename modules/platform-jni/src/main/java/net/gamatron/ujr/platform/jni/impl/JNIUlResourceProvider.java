package net.gamatron.ujr.platform.jni.impl;

import net.gamatron.ujr.core.platform.abstraction.UlResourceProvider;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

public class JNIUlResourceProvider implements UlResourceProvider {
    private final Path resources;

    public JNIUlResourceProvider(Path resources) {
        this.resources = resources.toAbsolutePath().normalize();
    }


    @Override
    public URI getResource(String path) {
        Path resolved = resources.resolve(path).normalize();
        return resolved.startsWith(resources) && Files.isRegularFile(resolved) ? resolved.toUri() : null;
    }
}
