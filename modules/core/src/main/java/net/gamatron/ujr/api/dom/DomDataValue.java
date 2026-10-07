package net.gamatron.ujr.api.dom;

/** Copied callback value. The value is Boolean, Long, Double, String or DomColor,
 * according to DomDataValueKind. Unknown kinds have a null value.
 */
public record DomDataValue(int kind, Object value) {}
