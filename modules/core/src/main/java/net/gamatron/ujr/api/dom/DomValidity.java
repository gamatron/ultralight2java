package net.gamatron.ujr.api.dom;

/** Snapshot of the native form control's validity state. */
public record DomValidity(boolean valueMissing, boolean typeMismatch, boolean patternMismatch,
        boolean tooLong, boolean tooShort, boolean rangeUnderflow, boolean rangeOverflow,
        boolean stepMismatch, boolean badInput, boolean customError, boolean valid) {}
