package net.gamatron.ujr.api.listener;

import net.gamatron.ujr.api.UltralightView;

/** Renderer-thread network policy. Requires a SDK edition above Free.
 * file/data URLs and synchronous XMLHttpRequests do not pass through it.
 */
@FunctionalInterface
public interface UltralightNetworkListener {
    boolean onNetworkRequest(UltralightView view, UltralightNetworkRequest request);
}
