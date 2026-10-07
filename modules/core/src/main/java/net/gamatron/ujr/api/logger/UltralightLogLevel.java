package net.gamatron.ujr.api.logger;

/**
 * Log levels, used with {@link UltralightLogger#logMessage(UltralightLogLevel, String)}.
 */
public enum UltralightLogLevel {
    /**
     * Error messages.
     */
    ERROR,

    /**
     * Warning messages.
     */
    WARNING,

    /**
     * Informational messages.
     */
    INFO,
    /** An unrecoverable SDK failure. */
    FATAL,
    /** Verbose diagnostics, enabled through the SDK diagnostics configuration. */
    DEBUG
}
