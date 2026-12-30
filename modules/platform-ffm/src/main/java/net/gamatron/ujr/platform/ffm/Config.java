package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.*;
import net.gamatron.ujr.api.config.*;
import net.gamatron.ujr.api.logger.UltralightLogLevel;

import static net.gamatron.ujr.api.logger.UltralightLogLevel.*;
import static net.gamatron.ujr.platform.ffm.Native.*;

final class Config {
    static final UltralightLogLevel[] LEVELS = {FATAL, ERROR, WARNING, INFO, DEBUG};

    static int uint(long value) {
        if (value < 0 || value > 0xffffffffL) throw new IllegalArgumentException("Expected uint32");
        return (int) value;
    }

    static MemorySegment create(UlConfig c) {
        var target = ptr("ulCreateConfig");
        try (var arena = Arena.ofConfined()) {
            run("ulConfigSetFontContrast", target, c.fontContrast);
            run("ulConfigSetFontStemDarkening", target, c.fontStemDarkening);
            run("ulConfigSetFontEmbolden", target, c.fontEmbolden);
            run("ulConfigSetEnablePhoton", target, c.enablePhoton);
            run("ulConfigSetEnablePhotonText", target, c.enablePhotonText);
            run("ulConfigSetPhotonTextMinPx", target, uint(c.photonTextMinPx));
            run("ulConfigSetPageSettleDelay", target, c.pageSettleDelay);
            run("ulConfigSetPageSettleTick", target, c.pageSettleTick);
            run("ulConfigSetIdleGCEnabled", target, c.idleGcEnabled);
            run("ulConfigSetIdleGCIdleTime", target, c.idleGcIdleTime);
            run("ulConfigSetMemoryProfile", target, c.memoryProfile.ordinal());
            run("ulConfigSetEffectQuality", target, c.effectQuality.ordinal());
            run("ulConfigSetMaxHeapSize", target, c.maxHeapSize);
            run("ulConfigSetIgnoreSSLErrors", target, c.ignoreSslErrors);
            run("ulConfigSetUseSystemCertificateStore", target, c.useSystemCertificateStore);
            run("ulConfigSetPaintFullLayers", target, c.paintFullLayers);
            run("ulConfigSetResourceSampleInterval", target, uint(c.resourceSampleInterval));
            run("ulConfigSetDeveloperMode", target, c.developerMode);
            run("ulConfigSetJavaScriptDiagnostics", target, c.javascriptDiagnostics.ordinal());
            run("ulConfigSetDOMDiagnostics", target, c.domDiagnostics.ordinal());
            run("ulConfigSetMinLogLevel", target, java.util.List.of(LEVELS).indexOf(c.minimumLogLevel));
            if (c.cachePath != null) run("ulConfigSetCachePath", target, string(arena, c.cachePath));
            run("ulConfigSetResourcePathPrefix", target, string(arena, c.resourcePathPrefix));
            run("ulConfigSetFaceWinding", target, c.faceWinding.ordinal());
            run("ulConfigSetFontHinting", target, c.fontHinting.ordinal());
            run("ulConfigSetFontGamma", target, c.fontGamma);
            run("ulConfigSetUserStylesheet", target, string(arena, c.userStylesheet));
            run("ulConfigSetForceRepaint", target, c.forceRepaint);
            run("ulConfigSetRecycleDelay", target, c.recycleDelay);
            run("ulConfigSetMemoryCacheSize", target, c.memoryCacheSize);
            run("ulConfigSetPageCacheSize", target, uint(c.pageCacheSize));
            run("ulConfigSetOverrideRAMSize", target, c.overrideRamSize);
            run("ulConfigSetMinLargeHeapSize", target, c.minLargeHeapSize);
            run("ulConfigSetMinSmallHeapSize", target, c.minSmallHeapSize);
            run("ulConfigSetNumRendererThreads", target, uint(c.numRendererThreads));
            run("ulConfigSetMaxUpdateTime", target, c.maxUpdateTime);
            run("ulConfigSetBitmapAlignment", target, uint(c.bitmapAlignment));
            return target;
        } catch (Throwable t) {
            run("ulDestroyConfig", target);
            throw t;
        }
    }

    static MemorySegment create(UlViewConfig c) {
        var target = ptr("ulCreateViewConfig");
        try (var arena = Arena.ofConfined()) {
            run("ulViewConfigSetDisplayId", target, uint(c.displayId));
            run("ulViewConfigSetPreferredColorScheme", target, c.preferredColorScheme.ordinal());
            if (!c.backgroundColor.isEmpty()) Colors.background(target, c.backgroundColor);
            run("ulViewConfigSetEnableCompositor", target, c.enableCompositor);
            run("ulViewConfigSetEnableCompositorDebugInfo", target, c.enableCompositorDebugInfo);
            run("ulViewConfigSetEnableCanvasFilters", target, c.enableCanvasFilters);
            run("ulViewConfigSetMatchNativeEditingBehavior", target, c.matchNativeEditingBehavior);
            run("ulViewConfigSetClipboardReadPolicy", target, c.clipboardReadPolicy.ordinal());
            run("ulViewConfigSetEnableHiddenTimerThrottling", target, c.enableHiddenTimerThrottling);
            run("ulViewConfigSetMaxRenderFps", target, uint(c.maxRenderFps));
            run("ulViewConfigSetJavaScriptCanOpenWindowsAutomatically", target, c.javascriptCanOpenWindowsAutomatically);
            run("ulViewConfigSetAllowUniversalAccessFromFileURLs", target, c.allowUniversalAccessFromFileUrls);
            run("ulViewConfigSetFontFamilyCursive", target, string(arena, c.fontFamilyCursive));
            run("ulViewConfigSetFontFamilyFantasy", target, string(arena, c.fontFamilyFantasy));
            run("ulViewConfigSetFontFamilyPictograph", target, string(arena, c.fontFamilyPictograph));
            run("ulViewConfigSetFontSizeDefault", target, uint(c.fontSizeDefault));
            run("ulViewConfigSetFontSizeFixed", target, uint(c.fontSizeFixed));
            run("ulViewConfigSetIsAccelerated", target, c.isAccelerated);
            run("ulViewConfigSetIsTransparent", target, c.isTransparent);
            run("ulViewConfigSetInitialDeviceScale", target, c.initialDeviceScale);
            run("ulViewConfigSetInitialFocus", target, c.initialFocus);
            run("ulViewConfigSetEnableImages", target, c.enableImages);
            run("ulViewConfigSetEnableJavaScript", target, c.enableJavascript);
            run("ulViewConfigSetFontFamilyStandard", target, string(arena, c.fontFamilyStandard));
            run("ulViewConfigSetFontFamilyFixed", target, string(arena, c.fontFamilyFixed));
            run("ulViewConfigSetFontFamilySerif", target, string(arena, c.fontFamilySerif));
            run("ulViewConfigSetFontFamilySansSerif", target, string(arena, c.fontFamilySansSerif));
            if (!c.userAgent.isEmpty()) run("ulViewConfigSetUserAgent", target, string(arena, c.userAgent));
            return target;
        } catch (Throwable t) {
            run("ulDestroyViewConfig", target);
            throw t;
        }
    }
}
