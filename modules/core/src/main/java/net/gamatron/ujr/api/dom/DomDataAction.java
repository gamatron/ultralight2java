package net.gamatron.ujr.api.dom;

/** Action values are copied; staging is borrowed and expires when the callback returns
 * or the binding is unbound. Source is null for an action of the bound type itself.
 */
public record DomDataAction(int slot, DomDataActionSource source, DomDataPayload[] payload, DomDataTable staging) {
    public DomDataAction { payload = payload.clone(); }
    @Override public DomDataPayload[] payload() { return payload.clone(); }
}
