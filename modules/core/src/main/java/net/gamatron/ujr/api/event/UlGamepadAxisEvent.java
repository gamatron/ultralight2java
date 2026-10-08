package net.gamatron.ujr.api.event;

/** Axis change for a connected gamepad; value is normalized to [-1, 1]. */
public record UlGamepadAxisEvent(long index, long axisIndex, double value) {
    public UlGamepadAxisEvent {
        UlGamepadEvent.requireIndex(index);
        UlGamepadEvent.requireIndex(axisIndex);
        if (!Double.isFinite(value) || value < -1 || value > 1) throw new IllegalArgumentException("Axis value must be finite and in [-1, 1]");
    }
}
