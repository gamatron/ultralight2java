package net.gamatron.ujr.api.editor;

/** Half-open range measured in UTF-16 code units. */
public record CompositionRange(long start, long end) {
    public CompositionRange {
        if (start < 0 || end < start || end > 0xFFFF_FFFFL) throw new IllegalArgumentException("Invalid UTF-16 range");
    }
}
