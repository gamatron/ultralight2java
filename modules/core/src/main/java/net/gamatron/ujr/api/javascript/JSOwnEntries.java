package net.gamatron.ujr.api.javascript;

/** One enumeration window. Closing it releases each owning value in the window. */
public record JSOwnEntries(String[] names, JSValue[] values, long totalCount) implements AutoCloseable {
    @Override public void close() { for (var value : values) value.close(); }
}
