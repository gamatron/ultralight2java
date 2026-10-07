package net.gamatron.ujr.api.dom;

/** One copied, named field of an action payload. */
public record DomDataPayload(String name, DomDataValue value) {}
