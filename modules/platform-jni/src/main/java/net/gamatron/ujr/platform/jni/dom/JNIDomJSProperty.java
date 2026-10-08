package net.gamatron.ujr.platform.jni.dom;

import net.gamatron.ujr.api.dom.*;

/** One SDK userdata owns both property handlers. */
public record JNIDomJSProperty(java.util.function.Function<DomJSContext, DomJSValue> getter,
                              java.util.function.BiPredicate<DomJSContext, DomJSValue> setter) {
    public JNIDomJSProperty { java.util.Objects.requireNonNull(getter, "getter"); }
}
