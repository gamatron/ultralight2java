package net.gamatron.ujr.platform.jni.dom;

import net.gamatron.ujr.api.dom.*;
import java.util.function.Consumer;
import java.util.function.BiConsumer;

/** Internal JNI entrypoints. Borrowed callback handles are invalidated on return.
 * Call retain() during a callback to keep an element or document handle afterward.
 */
public final class JNIDomCallbacks {
    private JNIDomCallbacks() {}
    @SuppressWarnings("unchecked")
    public static boolean filter(Object callback, long triggers, String origin, boolean mainFrame, boolean rulesAllow) {
        try (var borrowed = JNIDomTriggers.borrow(triggers)) {
            return ((java.util.function.Predicate<DomTriggersInjectionRequest>)callback).test(new DomTriggersInjectionRequest(borrowed, origin, mainFrame, rulesAllow));
        }
    }
    @SuppressWarnings("unchecked")
    public static void record(Object callback, long record, long unused) {
        var active = new java.util.concurrent.atomic.AtomicBoolean(true);
        try (var value = JNIDomDataRecord.wrap(record, active::get)) {
            ((Consumer<DomDataRecord>) callback).accept(value);
        } finally { active.set(false); }
    }
    @SuppressWarnings("unchecked")
    public static void event(Object callback, long event, long unused) {
        try (var value = JNIDomEvent.borrow(event)) {
            ((Consumer<DomEvent>) callback).accept(value);
        }
    }
    @SuppressWarnings("unchecked")
    public static void delegated(Object callback, long event, long target) {
        try (var value = JNIDomEvent.borrow(event); var element = JNIDomElement.borrow(target)) {
            ((BiConsumer<DomEvent, DomElement>) callback).accept(value, element);
        }
    }
    @SuppressWarnings("unchecked")
    public static void ready(Object callback, long document, long unused) {
        try (var value = JNIDomDocument.borrow(document)) {
            ((Consumer<DomDocument>) callback).accept(value);
        }
    }
}
