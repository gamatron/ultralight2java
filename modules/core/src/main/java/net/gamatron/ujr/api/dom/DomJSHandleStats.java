package net.gamatron.ujr.api.dom;

/** Copied SDK handle counts. Type counts are indexed by DomJSType constants. */
public record DomJSHandleStats(long totalValues, long[] valuesByType, long weakRefs) {
    public DomJSHandleStats { valuesByType = valuesByType.clone(); }
    @Override public long[] valuesByType() { return valuesByType.clone(); }
}
