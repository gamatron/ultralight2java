package net.gamatron.ujr.api.dom;

/** Copied script error details; remains readable after navigation or handle release. */
public final class DomJSException extends RuntimeException {
    private final int type;
    private final String sourceURL;
    private final long line, column;
    private final String scriptStack;
    public DomJSException(int type, String message, String sourceURL, long line, long column, String scriptStack) {
        super(message); this.type = type; this.sourceURL = sourceURL;
        this.line = line; this.column = column; this.scriptStack = scriptStack;
    }
    public int type() { return type; }
    public String sourceURL() { return sourceURL; }
    public long line() { return line; }
    public long column() { return column; }
    public String scriptStack() { return scriptStack; }
}
