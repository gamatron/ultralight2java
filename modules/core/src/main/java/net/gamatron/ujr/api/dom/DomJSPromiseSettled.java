package net.gamatron.ujr.api.dom;

/** Callback-scoped handles. A null result with rejected=true means the page disappeared. */
public record DomJSPromiseSettled(DomJSContext context, DomJSValue result, boolean rejected) {}
