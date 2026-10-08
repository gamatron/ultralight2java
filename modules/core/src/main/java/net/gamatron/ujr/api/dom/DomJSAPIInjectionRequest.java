package net.gamatron.ujr.api.dom;

import net.gamatron.ujr.api.UltralightView;

/** Copied injection metadata and a callback-scoped API handle. The View facade
 * uses the original Java backend; it does not acquire another SDK View reference.
 */
public record DomJSAPIInjectionRequest(UltralightView view, DomJSAPI api, String origin, boolean mainFrame, boolean rulesAllow) {}
