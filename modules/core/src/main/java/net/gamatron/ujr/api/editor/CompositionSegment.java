package net.gamatron.ujr.api.editor;

import net.gamatron.ujr.api.dom.DomColor;
import java.util.Objects;

/** SDK composition styling. Unset colors use the text color and no background fill. */
public record CompositionSegment(CompositionRange range, DomColor underlineColor, DomColor backgroundColor, boolean thick) {
    public CompositionSegment {
        Objects.requireNonNull(range); Objects.requireNonNull(underlineColor); Objects.requireNonNull(backgroundColor);
    }
    public CompositionSegment(CompositionRange range, boolean thick) { this(range, DomColor.unset(), DomColor.unset(), thick); }
}
