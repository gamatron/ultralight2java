package net.gamatron.ujr.api.dom;

/** Snapshot of a DOM rectangle in CSS pixels, relative to its frame's viewport. */
public record DomRect(double x, double y, double width, double height) {
    public static DomRect fromNative(double[] values) {
        if (values.length != 4) throw new IllegalArgumentException("Expected four rectangle coordinates");
        return new DomRect(values[0], values[1], values[2], values[3]);
    }
}
