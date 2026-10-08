package net.gamatron.ujr.api.dom;

/** A borrowed call and an owning promise resolver. Retain call handles before
 * asynchronous use. Complete and close the resolver when work finishes.
 */
public record DomJSAsyncCall(DomJSCall call, DomJSPromiseResolver resolver) {}
