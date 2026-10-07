package net.gamatron.ujr.api.clipboard;

/**
 * Clipboard interface.
 * <p>
 * This is used for reading and writing data to the platform Clipboard.
 * <p>
 * You will need to provide your own implementation of this.
 * {@link net.gamatron.ujr.api.UltralightPlatform#setClipboard(UltralightClipboard)}.
 */
public interface UltralightClipboard {
    /** Read all supported MIME representations. Legacy implementations supply plain text. */
    default ClipboardData read() { String text = readPlainText(); return text == null ? ClipboardData.empty() : ClipboardData.text(text); }
    /** Replace the clipboard atomically. Legacy implementations keep the plain-text entry. */
    default void write(ClipboardData data) { writePlainText(data.asText()); }
    /**
     * Clear the clipboard.
     */
    void clear();

    /**
     * Read plain text from the clipboard.
     *
     * @return the clipboard contents as a string
     */
    String readPlainText();

    /**
     * Write plain text to the clipboard.
     *
     * @param text the text to write to the clipboard
     */
    void writePlainText(String text);
}
