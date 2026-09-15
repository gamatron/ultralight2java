package net.gamatron.ujr.platform.jni.impl.javascript;

import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContextGroup;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContextGroupFactory;

public class JNIJSCJSContextGroupFactory implements JSCJSContextGroupFactory {
    @Override
    public JSCJSContextGroup create() {
        return nativeCreate();
    }

    private native JNIJSCJSContextGroup nativeCreate();
}
