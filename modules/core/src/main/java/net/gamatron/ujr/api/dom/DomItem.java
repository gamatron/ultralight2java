package net.gamatron.ujr.api.dom;

/** A node or literal text for append/prepend/before/after/replace operations. */
public record DomItem(DomNode node, String text) {
    public DomItem {
        if ((node == null) == (text == null)) throw new IllegalArgumentException("Provide exactly one node or text");
    }
    public static DomItem node(DomNode node) { return new DomItem(java.util.Objects.requireNonNull(node), null); }
    public static DomItem text(String text) { return new DomItem(null, java.util.Objects.requireNonNull(text)); }
}
