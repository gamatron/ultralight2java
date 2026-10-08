package net.gamatron.ujr.platform.jni.dom;

/** Internal constructor result: an instance, optional Java ownership token and consumed error. */
public record JNIDomJSConstructionResult(long instance, AutoCloseable holder, long exception) {}
