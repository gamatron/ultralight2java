package net.gamatron.ujr.platform.ffm;

import net.gamatron.ujr.core.platform.option.PlatformEnvironmentOptionContainer;
import net.gamatron.ujr.core.platform.option.std.CommonPlatformOptions;
import net.gamatron.ujr.core.platform.provider.*;

public final class FfmFactory implements PlatformEnvironmentProviderFactory {
    @Override public String backendName() { return "ffm"; }

    @Override public PlatformEnvironmentProvider create(PlatformEnvironmentOptionContainer options) {
        var common = options.require(CommonPlatformOptions.class);
        var platform = common.platformIdentification();
        String target = platform.getName() + "-" + platform.getArch();
        if (Runtime.version().feature() >= 25 && java.util.Set.of("linux-x64", "windows-x64", "mac-arm64").contains(target)) {
            return FfmProvider.create(common.ultralightDirectory());
        }
        return new PlatformEnvironmentProvider() {
            @Override public boolean supportsThisEnvironment() { return false; }
            @Override public void performLoading() {
                throw new net.gamatron.ujr.core.platform.UnsupportedPlatformEnvironmentException(
                        "FFM needs JDK 25 on Linux x64, Windows x64 or macOS arm64");
            }
            @Override public <T> T tryProvideApi(Class<T> type) { return null; }
            @Override public void cleanup() {}
        };
    }
}
