package net.gamatron.ujr.api.dom;

/** Borrowed function-call handles, valid only during the callback. Retain before keeping one. */
public record DomJSCall(DomJSContext context, DomJSValue thisValue, DomJSValue[] arguments) {
    public DomJSCall { arguments = arguments.clone(); }
    @Override public DomJSValue[] arguments() { return arguments.clone(); }
}
