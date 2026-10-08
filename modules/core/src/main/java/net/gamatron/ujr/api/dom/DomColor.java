package net.gamatron.ujr.api.dom;

/** Straight-alpha SDK color. Space 0 is sRGB; flags 1 means set and 2 means invalid. */
public record DomColor(float r, float g, float b, float a, int space, int flags) {
    public DomColor {
        if (space < 0 || space > 255 || flags < 0 || flags > 255) throw new IllegalArgumentException("Color space/flags must fit a byte");
    }
    public static DomColor rgba(float r, float g, float b, float a) { return new DomColor(r, g, b, a, 0, 1); }
    public static DomColor unset() { return new DomColor(0, 0, 0, 0, 0, 0); }
    /** Parse CSS with the active SDK platform. Embedded NUL is rejected; null yields an invalid color. */
    public static DomColor parse(String css) { return net.gamatron.ujr.api.UltralightPlatform.instance().parseColor(css); }
    /** SDK CSS hex serialization, quantized to 8-bit channels; unset/invalid colors produce empty text. */
    public String toHexString() { return net.gamatron.ujr.api.UltralightPlatform.instance().colorToHexString(this); }
    public boolean isSet() { return (flags & 1) != 0; }
    public boolean isInvalid() { return (flags & 2) != 0; }
}
