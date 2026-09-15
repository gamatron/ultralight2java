package net.gamatron.ujr.core.platform.abstraction.javascript;

import net.gamatron.ujr.api.javascript.JSClassBuilder;

public interface JSCJSClassFactory {
    JSCJSClass newClass(JSClassBuilder builder);
}
