package net.gamatron.ujr.platform.jni.wrapper.logger;

import net.gamatron.ujr.api.logger.UltralightLogLevel;
import net.gamatron.ujr.api.logger.UltralightLogger;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import java.lang.ref.WeakReference;

public class JNIUlLogger {
    private final WeakReference<UltralightLogger> delegate;

    public JNIUlLogger(UltralightLogger delegate) {
        this.delegate = new WeakReference<>(delegate);
    }

    @NativeAccess
    public void logMessage(UltralightLogLevel logLevel, String message) {
        UltralightLogger value = delegate.get();
        if (value != null) value.logMessage(logLevel, message);
    }
}
