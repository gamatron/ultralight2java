package net.gamatron.ujr.api.dom;

/** Opaque native instance identity and callback-scoped page context. */
public record DomJSInstanceContext(long instance, DomJSContext context) {}
