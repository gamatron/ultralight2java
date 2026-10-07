package net.gamatron.ujr.api.clipboard;

import java.util.HashSet;
import java.util.Objects;

/** Immutable ordered SDK 2 clipboard payload. Values are strings, copied byte arrays, or null (empty). */
public final class ClipboardData {
    private final String[] types;
    private final Object[] values;
    private final String sourceUrl;

    public ClipboardData(String[] types, Object[] values, String sourceUrl) {
        if (types.length != values.length) throw new IllegalArgumentException("Mismatched clipboard entries");
        this.types = types.clone();
        this.values = copy(values);
        this.sourceUrl = Objects.requireNonNull(sourceUrl);
        var seen = new HashSet<String>();
        for (String type : this.types) {
            if (Objects.requireNonNull(type).isEmpty() || !seen.add(type)) throw new IllegalArgumentException("Empty or duplicate clipboard type");
        }
    }
    private static Object[] copy(Object[] values) {
        Object[] result = values.clone();
        for (int i = 0; i < result.length; i++) {
            if (result[i] instanceof byte[] bytes) result[i] = bytes.clone();
            else if (result[i] != null && !(result[i] instanceof String)) throw new IllegalArgumentException("Clipboard values must be text or bytes");
        }
        return result;
    }
    public static ClipboardData empty() { return new ClipboardData(new String[0], new Object[0], ""); }
    public static ClipboardData text(String text) { return new ClipboardData(new String[]{"text/plain"}, new Object[]{Objects.requireNonNull(text)}, ""); }
    public String[] types() { return types.clone(); }
    public Object[] values() { return copy(values); }
    public String sourceUrl() { return sourceUrl; }
    public String asText() {
        for (int i = 0; i < types.length; i++) if (types[i].equals("text/plain") && values[i] instanceof String text) return text;
        return "";
    }
}
