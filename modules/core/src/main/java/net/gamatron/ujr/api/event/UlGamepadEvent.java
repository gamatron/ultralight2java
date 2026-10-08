package net.gamatron.ujr.api.event;

import java.util.Objects;

/** Connection change for a slot previously described by setGamepadDetails(). */
public record UlGamepadEvent(UlGamepadEventType type, long index) {
    public UlGamepadEvent {
        Objects.requireNonNull(type, "type");
        requireIndex(index);
    }

    static void requireIndex(long value) {
        if (value < 0 || value > 0xffff_ffffL) throw new IllegalArgumentException("Gamepad index must be uint32");
    }
}
