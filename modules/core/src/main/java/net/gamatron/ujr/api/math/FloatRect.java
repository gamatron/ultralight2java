package net.gamatron.ujr.api.math;

/** Copied SDK Rect coordinates; units depend on the API (CSS pixels or texture UV). */
public record FloatRect(float left, float top, float right, float bottom) {
    public float width() { return right - left; }
    public float height() { return bottom - top; }
}
