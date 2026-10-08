package net.gamatron.ujr.api.dom;

/** Origin/frame/rules are copied. Triggers is borrowed and expires at callback return.
 * The request belongs to the View on which the filter was installed.
 */
public record DomTriggersInjectionRequest(DomTriggers triggers, String origin, boolean mainFrame, boolean rulesAllow) {}
