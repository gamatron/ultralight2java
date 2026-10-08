package net.gamatron.ujr.api.event;

/** Button change for a connected gamepad; any value greater than zero is pressed. */
public record UlGamepadButtonEvent(long index, long buttonIndex, double value) {
    public UlGamepadButtonEvent {
        UlGamepadEvent.requireIndex(index);
        UlGamepadEvent.requireIndex(buttonIndex);
        if (!Double.isFinite(value) || value < 0 || value > 1) throw new IllegalArgumentException("Button value must be finite and in [0, 1]");
    }
}
