package net.gamatron.ujr.api.dom;

/** Copied SDK error fields; no native strings remain owned by this record. */
public record DomJSErrorDetails(int type, String message, String sourceURL, long line, long column, String scriptStack) {}
