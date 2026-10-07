package net.gamatron.ujr.api.dom;

/** Success plus the native operation's separate integer result. */
public record DomIntResult(boolean success, int value) {}
