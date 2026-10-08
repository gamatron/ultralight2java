package net.gamatron.ujr.api.editor;

import net.gamatron.ujr.api.config.*;
import net.gamatron.ujr.api.math.FloatRect;

/** Copied focused-element state. An IME should be active while mutable and viewHasFocus. */
public record EditableState(UlEditableType type, boolean mutable, boolean viewHasFocus, UlInputMode inputMode, UlEnterKeyHint enterKeyHint, FloatRect bounds) {
    public EditableState(int type, boolean mutable, boolean viewHasFocus, int inputMode, int enterKeyHint, FloatRect bounds) {
        this(UlEditableType.values()[type], mutable, viewHasFocus, UlInputMode.values()[inputMode], UlEnterKeyHint.values()[enterKeyHint], bounds);
    }
}
