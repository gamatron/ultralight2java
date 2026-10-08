package net.gamatron.ujr.platform.jni.dom;

/** Native collector signals completion without retaining the Java View. */
final class DomViewAttachment {
    volatile boolean attached = true;
}
