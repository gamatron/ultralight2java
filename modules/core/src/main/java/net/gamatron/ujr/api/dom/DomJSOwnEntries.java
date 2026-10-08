package net.gamatron.ujr.api.dom;

/** One enumeration attempt. Total count can exceed the capacity; close all returned values. */
public final class DomJSOwnEntries implements AutoCloseable {
    private final String[] names;
    private final DomJSValue[] values;
    private final long totalCount;
    public DomJSOwnEntries(String[] names, DomJSValue[] values, long totalCount) {
        if (names.length != values.length) throw new IllegalArgumentException("Entry name/value count differs");
        this.names = names.clone(); this.values = values.clone(); this.totalCount = totalCount;
    }
    public String[] names() { return names.clone(); }
    public DomJSValue[] values() { return values.clone(); }
    public long totalCount() { return totalCount; }
    @Override public void close() { for (var value : values) if (value != null) value.close(); }
}
