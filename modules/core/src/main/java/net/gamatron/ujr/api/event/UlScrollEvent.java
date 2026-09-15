package net.gamatron.ujr.api.event;

// TODO: fix doc comment references

/**
 * A generic scroll event.
 *
 * @see net.gamatron.ujr.api.UltralightView#fireScrollEvent(UlScrollEvent)
 */
public class UlScrollEvent {
    /**
     * Scroll granularity type.
     */
    public UlScrollEventType type;

    /**
     * Horizontal scroll amount.
     */
    public int deltaX;

    /**
     * Vertical scroll amount.
     */
    public int deltaY;
}
