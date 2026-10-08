package net.gamatron.ujr.api.dom;

/** Detached instance identity and optionally returned ownership token.
 * A returned holder is yours to close. While protected, ownership stays with
 * the SDK and holder is null even though instance can be nonzero. A null holder
 * can also mean a non-owning or destructor-owned wrapper; track its provenance.
 */
public record DomJSDetachedInstance(long instance, AutoCloseable holder) {}
