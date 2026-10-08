package net.gamatron.ujr.api.dom;

/** Opaque native instance identity and borrowed method-call handles. */
public record DomJSInstanceCall(long instance, DomJSCall call) {}
