package net.gamatron.ujr.api.listener;

import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.editor.EditableState;

/** Renderer-thread input-method notifications from SDK 2. */
public interface UltralightEditorListener {
    /** Can run inside focus/unfocus. Wait until return before changing focus or page content. */
    default void onChangeEditableState(UltralightView view, EditableState state) {}
    /** Query composition/caret geometry to place the candidate window. */
    default void onUpdateComposition(UltralightView view) {}
    /** Page ended the composition itself; its text remains committed. Cancel the OS IME without reinserting. */
    default void onDiscardComposition(UltralightView view) {}
}
