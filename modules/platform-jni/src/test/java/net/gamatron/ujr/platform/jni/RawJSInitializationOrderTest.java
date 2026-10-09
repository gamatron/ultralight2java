package net.gamatron.ujr.platform.jni;

import net.gamatron.ujr.api.UltralightPlatform;
import net.gamatron.ujr.api.UltralightRenderer;
import net.gamatron.ujr.api.javascript.JSClass;
import net.gamatron.ujr.api.javascript.JSGlobalContext;
import net.gamatron.ujr.core.UltralightJava;
import net.gamatron.ujr.core.platform.PlatformEnvironment;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

// This SDK process initialization contract needs its own JVM (Gradle forkEvery=1).
class RawJSInitializationOrderTest {
    @Test
    void linuxRejectsRendererAfterStandaloneContextInsteadOfCrashing() throws Exception {
        assumeTrue(System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).contains("linux"));
        try (var runtime = new UltralightJava(PlatformEnvironment.load())) {
            runtime.activate();
            try (var context = new JSGlobalContext((JSClass)null)) {
                try (var value = context.evaluateScript("6 * 7", null,null,1)) { assertEquals(42, value.toNumber()); }
            }
            UltralightPlatform.instance().usePlatformFontLoader();
            var failure = assertThrows(IllegalStateException.class, UltralightRenderer::getOrCreate);
            assertTrue(failure.getMessage().contains("before standalone JavaScript"));
        }
    }
}
