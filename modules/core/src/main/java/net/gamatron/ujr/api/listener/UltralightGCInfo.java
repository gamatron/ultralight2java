package net.gamatron.ujr.api.listener;
/** Copied SDK heap snapshot. heapBytes is an unsigned 64-bit bit pattern. */
public record UltralightGCInfo(double pressure, double timeSinceLastCollectMillis, long heapBytes) {}
