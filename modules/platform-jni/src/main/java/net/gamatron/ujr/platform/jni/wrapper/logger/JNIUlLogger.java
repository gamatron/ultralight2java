package net.gamatron.ujr.platform.jni.wrapper.logger;

import net.gamatron.ujr.api.logger.UltralightLogLevel;
import net.gamatron.ujr.api.logger.UltralightLogger;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;

public class JNIUlLogger {
    private final UltralightLogger delegate;

    public JNIUlLogger(UltralightLogger delegate) {
        this.delegate = delegate;
    }

    @NativeAccess
    public void logMessage(UltralightLogLevel logLevel, String message) {
        delegate.logMessage(logLevel, message);
    }
}
