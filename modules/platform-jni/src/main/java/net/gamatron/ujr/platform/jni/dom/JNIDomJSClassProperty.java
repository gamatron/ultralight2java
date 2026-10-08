package net.gamatron.ujr.platform.jni.dom;

import net.gamatron.ujr.api.dom.*;
import java.util.function.*;

public record JNIDomJSClassProperty(Function<DomJSInstanceContext, DomJSValue> getter,
                                   BiPredicate<DomJSInstanceContext, DomJSValue> setter) {
    public JNIDomJSClassProperty { java.util.Objects.requireNonNull(getter, "getter"); }
}
