# Native Editor with SDK 2

Editor operations target the focused editable element in a View. All calls and notifications use the renderer thread. Commands, surrounding-text access and composition are available through `UltralightView`; the SDK's borrowed Editor pointer is obtained for each call and never stored separately.

`executeEditingCommand` and `canExecuteEditingCommand` use `UlEditorCommand`. `insertText` replaces the current selection. `textInRange` and `replaceTextInRange` use UTF-16 offsets within the focused input, textarea or editable region. Offsets match DOM `selectionStart`/`selectionEnd`, including two units for a supplementary character such as an emoji. Replacement is one undo step and cancels any active composition first.

`selectionOffsets()` returns a copied `CompositionRange`, or null when the selection is unavailable. `compositionOffsets()` returns the active marked range, or null when no composition is active. Java ranges hold unsigned 32-bit offsets in longs and reject negative, reversed or overflowing values.

```java
var markedText = "Ž🐎"; // Three UTF-16 units.
var segments = new CompositionSegment[] {
    new CompositionSegment(new CompositionRange(0, 1), false),
    new CompositionSegment(new CompositionRange(1, 3), true)
};
view.setComposition(markedText, segments, new CompositionRange(3, 3));
// Later: commitComposition(finalText), finishComposition(), or cancelComposition().
```

The selection passed to `setComposition` is relative to the new composition text. Null segments lets the SDK underline the whole composition. A segment can specify `DomColor` underline/background colors and whether its underline is thick; unset colors use the text color and no background fill. Updating replaces previous in-progress text. An empty string cancels it. `commitComposition` applies final text, `finishComposition` keeps the current text and `cancelComposition` removes it. SDK methods return false when the focused target cannot accept the operation.

`caretBounds`, `compositionBounds` and `compositionCharacterBounds` return copied `FloatRect` coordinates (left/top/right/bottom) in viewport CSS pixels. Multiply by `deviceScale` to obtain device pixels. Composition queries return all-zero bounds when inactive or when the character index is out of range. `compositionCharacterCount` is measured in UTF-16 units. Index zero is the stable candidate-window anchor recommended by the SDK.

Install an `UltralightEditorListener` with `setEditorListener`; null removes it. `editorListener()` returns the registered Java handler. The native adapter does not retain the Java View or delegate through a strong cycle, and collection/close detaches its native listener. Replacement during a callback keeps the old adapter alive until return.

```java
view.setEditorListener(new UltralightEditorListener() {
    @Override public void onChangeEditableState(UltralightView view, EditableState state) {
        // Enable the OS IME while state.mutable() && state.viewHasFocus().
    }
    @Override public void onUpdateComposition(UltralightView view) {
        var candidateAnchor = view.compositionCharacterBounds(0);
    }
    @Override public void onDiscardComposition(UltralightView view) {
        // Cancel the OS composition without inserting it again.
    }
});
```

`EditableState` copies the focused element's type, mutability, View focus, input mode, Enter-key hint and bounds. Its enums are generated from the bundled SDK's Editor header. Notifications can occur inside `focus()`/`unfocus()`; do not change focus or page content in `onChangeEditableState`. Wait until it returns. `onDiscardComposition` means the page has already kept the in-progress text as final text (for example when focus moves away). Exceptions from Java callbacks propagate after the native boundary.

`DOMTest` exercises these methods against a real text input: styled emoji composition, UTF-16 ranges, geometry, finish/cancel/commit, surrounding-text replacement, read-only targets, focus state, callback replacement and exception transfer. SDK compilation covers the 16 Editor operations; `ulViewGetEditor` is represented by their per-call C++ `View::editor()` access. The three EditorListener callbacks are also bound.

The rendered test also checks red underline pixels within the first composed character. In the bundled 2.0.0-beta.2 Windows SDK, the supplied green background fill is not visible in this input fixture, even when an opaque green Color is assigned directly in C++ (bypassing Java color conversion). The binding passes the background color unchanged. The successful test does not assert that missing fill is desired behavior. Diagnostic evidence is in `build/sdk2-editor-native-color-oracle.log` and its PNG; the normal styled composition capture is `modules/platform-jni/build/editor-composition.png`.
