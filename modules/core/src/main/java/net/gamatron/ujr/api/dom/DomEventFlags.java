package net.gamatron.ujr.api.dom;

/** Flags used by addEventListener and DOM triggers. Combine with bitwise OR. */
public final class DomEventFlags {
    private DomEventFlags() {}
    public static final int NONE = 0, CAPTURE = 1, ONCE = 2, PASSIVE = 4, NOT_PASSIVE = 8;
    public static final int BUBBLES = 1, CANCELABLE = 2, COMPOSED = 4;
}
