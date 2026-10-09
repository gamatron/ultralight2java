package net.gamatron.ujr.core.platform.abstraction.javascript;

/** Platform result of an own-entry enumeration window. */
public record JSCOwnEntries(String[] names, JSCJSValue[] values, long totalCount) {}
