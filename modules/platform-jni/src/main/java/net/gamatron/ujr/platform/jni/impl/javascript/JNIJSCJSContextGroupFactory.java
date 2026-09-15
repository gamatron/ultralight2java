package net.gamatron.ujr.platform.jni.impl.javascript;

import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContextGroup;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSContextGroupFactory;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;

public class JNIJSCJSContextGroupFactory implements JSCJSContextGroupFactory {
    @Override
    public JSCJSContextGroup create() {
        ObjectCollector.enterNativeBoundary();
        return nativeCreate();
    }

    private native JNIJSCJSContextGroup nativeCreate();
}
