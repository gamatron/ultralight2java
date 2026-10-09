package net.gamatron.ujr.api.javascript;

/** Copied error details. Missing strings are null; unknown source positions are zero. */
public record JSErrorDetails(JSErrorType type, String message, String sourceURL,
                             long line, long column, String stack) {
    /** Used by platform implementations with JavaScriptCore's numeric error category. */
    public JSErrorDetails(int type, String message, String sourceURL, long line, long column, String stack) {
        this(JSErrorType.values()[type], message, sourceURL, line, column, stack);
    }
}
