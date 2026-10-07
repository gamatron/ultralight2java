package net.gamatron.ujr.api.dom;

/** Stable C API data-kind constants used by DomDataTypeBuilder. */
public final class DomDataValueKind {
    private DomDataValueKind() {}
    public static final int BOOL = 0, INT64 = 1, DOUBLE = 2, STRING = 3, STYLE_VALUE = 4,
            COLOR = 5, OBJECT = 6, LIST = 7, ACTION = 8;
}
