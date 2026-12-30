package net.gamatron.ujr.platform.jni;

import net.gamatron.ujr.core.platform.option.PlatformEnvironmentOptionContainer;
import net.gamatron.ujr.core.platform.provider.PlatformEnvironmentProvider;
import net.gamatron.ujr.core.platform.provider.PlatformEnvironmentProviderFactory;

/**
 * Provider factory for the JNI platform provider.
 * <p>
 * This class is provided as service in META-INF/services.
 */
public class UJRJniPlatformProviderFactory implements PlatformEnvironmentProviderFactory {
    @Override public String backendName() { return "jni"; }

    @Override
    public PlatformEnvironmentProvider create(PlatformEnvironmentOptionContainer options) {
        return new UJRJniPlatformProvider(options);
    }
}
