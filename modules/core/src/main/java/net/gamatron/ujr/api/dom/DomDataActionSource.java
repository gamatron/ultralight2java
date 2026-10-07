package net.gamatron.ujr.api.dom;

/** Copied list-row identity for an action originating in ul-for markup. */
public record DomDataActionSource(int listSlot, boolean stringKey, long intKey, String key) {}
