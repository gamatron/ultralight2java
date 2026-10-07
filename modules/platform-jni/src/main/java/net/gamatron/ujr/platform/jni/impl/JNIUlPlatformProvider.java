package net.gamatron.ujr.platform.jni.impl;

import net.gamatron.ujr.api.bitmap.UlBitmapFormat;
import net.gamatron.ujr.api.config.UlConfig;
import net.gamatron.ujr.api.config.UlFaceWinding;
import net.gamatron.ujr.api.config.UlFontHinting;
import net.gamatron.ujr.api.config.UlViewConfig;
import net.gamatron.ujr.api.config.UlColorScheme;
import net.gamatron.ujr.api.config.UlClipboardReadPolicy;
import net.gamatron.ujr.api.config.UlMemoryProfile;
import net.gamatron.ujr.api.config.UlEffectQuality;
import net.gamatron.ujr.api.config.UlDiagnosticsLevel;
import net.gamatron.ujr.api.cursor.UlCursor;
import net.gamatron.ujr.api.event.*;
import net.gamatron.ujr.api.javascript.JSClassAttribute;
import net.gamatron.ujr.api.javascript.JSPropertyAttribute;
import net.gamatron.ujr.api.javascript.JSType;
import net.gamatron.ujr.api.javascript.JSTypedArrayType;
import net.gamatron.ujr.api.listener.UlMessageLevel;
import net.gamatron.ujr.api.listener.UlMessageSource;
import net.gamatron.ujr.api.logger.UltralightLogLevel;
import net.gamatron.ujr.api.math.IntRect;
import net.gamatron.ujr.core.platform.abstraction.UlPlatform;
import net.gamatron.ujr.core.platform.abstraction.UlPlatformProvider;
import net.gamatron.ujr.platform.jni.ffi.NativeAccessOther;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;

// Below is a list of classes for which it was not worth creating wrappers,
// so instead they are directly targeted with @NativeAccessOther
@NativeAccessOther({
        // We need native access to instances of Ul[View]Config and related classes
        UlConfig.class,
        UlViewConfig.class,
        UlFaceWinding.class,
        UlFontHinting.class,
        UlColorScheme.class,
        UlClipboardReadPolicy.class,
        UlMemoryProfile.class,
        UlEffectQuality.class,
        UlDiagnosticsLevel.class,
        UltralightLogLevel.class,

        // We also need access to event classes
        UlKeyEvent.class,
        UlKeyEventType.class,
        UlKeyEventModifiers.class,
        UlMouseEvent.class,
        UlMouseEventType.class,
        UlMouseButton.class,
        UlScrollEvent.class,
        UlScrollEventType.class,

        // View listener related classes
        UlMessageSource.class,
        UlMessageLevel.class,
        UlCursor.class,
        IntRect.class,

        // Bitmap formats
        UlBitmapFormat.class,

        // JavaScript interop
        JSType.class,
        JSTypedArrayType.class,
        JSPropertyAttribute.class,
        JSClassAttribute.class,
})
public class JNIUlPlatformProvider implements UlPlatformProvider {
    private JNIUlPlatform platform;

    @Override
    public UlPlatform instance() {
        if (platform == null) {
            ObjectCollector.enterNativeBoundary();
            // Not cached yet, so we need to retrieve the native instance
            platform = nativeInstance();
        }

        return platform;
    }

    /**
     * Retrieves the native instance of the underlying Ultralight Platform.
     * <p>
     * This corresponds to the native function {@code ultralight::Platform::instance()}.
     *
     * @return the native instance of the underlying Ultralight Platform
     */
    private native JNIUlPlatform nativeInstance();
}
