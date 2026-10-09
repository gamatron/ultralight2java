package net.gamatron.ujr.platform.jni.impl.javascript;

import net.gamatron.ujr.api.javascript.JSClassAttribute;
import net.gamatron.ujr.api.javascript.JSClassBuilder;
import net.gamatron.ujr.api.javascript.JSPropertyAttribute;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSClass;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSClassFactory;
import net.gamatron.ujr.platform.jni.impl.javascript.callbacks.*;
import net.gamatron.ujr.platform.jni.gc.NativeResource;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;

public class JNIJSCJSClassFactory implements JSCJSClassFactory {
    @Override
    public JSCJSClass newClass(JSClassBuilder builder) {
        ObjectCollector.enterNativeBoundary();
        JNIJSCJSObject.validateUTF8Name(builder.getName());
        for (var value : builder.getStaticValues()) JNIJSCJSObject.validateUTF8Name(value.getName());
        for (var function : builder.getStaticFunctions()) JNIJSCJSObject.validateUTF8Name(function.getName());
        if (builder.getParentClass() != null && builder.getParentClass().getClazz() instanceof NativeResource) {
            ((NativeResource) builder.getParentClass().getClazz()).validateNativeResource();
        }
        JNIJSCClassDefinition definition = new JNIJSCClassDefinition();

        definition.name = builder.getName();
        definition.attributes = builder.getAttributes().toArray(new JSClassAttribute[0]);
        definition.parentClass = builder.getParentClass() != null ? builder.getParentClass().getClazz() : null;

        if (!builder.getStaticValues().isEmpty()) {
            definition.staticValues = new JNIJSCJSStaticValue[builder.getStaticValues().size()];

            int i = 0;
            for (JSClassBuilder.JSStaticValue value : builder.getStaticValues()) {
                definition.staticValues[i] = new JNIJSCJSStaticValue();
                definition.staticValues[i].name = value.getName();
                definition.staticValues[i].attributes = value.getAttributes().toArray(new JSPropertyAttribute[0]);
                definition.staticValues[i].getProperty = value.getGetPropertyCallback() == null ? null : new JNIJSCJSObjectGetPropertyCallback(value.getGetPropertyCallback());
                definition.staticValues[i].setProperty = value.getSetPropertyCallback() == null ? null : new JNIJSCJSObjectSetPropertyCallback(value.getSetPropertyCallback());

                i++;
            }
        }

        if (!builder.getStaticFunctions().isEmpty()) {
            definition.staticFunctions = new JNIJSCJSStaticFunction[builder.getStaticFunctions().size()];

            int i = 0;
            for (JSClassBuilder.JSStaticFunction function : builder.getStaticFunctions()) {
                definition.staticFunctions[i] = new JNIJSCJSStaticFunction();
                definition.staticFunctions[i].name = function.getName();
                definition.staticFunctions[i].attributes = function.getAttributes().toArray(new JSPropertyAttribute[0]);
                definition.staticFunctions[i].callAsFunction = new JNIJSCJSObjectCallAsFunctionCallback(function.getCallAsFunctionCallback());

                i++;
            }
        }

        definition.initialize = builder.getInitializeCallback() != null ? new JNIJSCJSObjectInitializeCallback(builder.getInitializeCallback()) : null;
        definition.finalize = builder.getFinalizeCallback() != null ? new JNIJSCJSObjectFinalizeCallback(builder.getFinalizeCallback()) : null;
        definition.hasProperty = builder.getHasPropertyCallback() != null ? new JNIJSCJSObjectHasPropertyCallback(builder.getHasPropertyCallback()) : null;
        definition.getProperty = builder.getGetPropertyCallback() != null ? new JNIJSCJSObjectGetPropertyCallback(builder.getGetPropertyCallback()) : null;
        definition.setProperty = builder.getSetPropertyCallback() != null ? new JNIJSCJSObjectSetPropertyCallback(builder.getSetPropertyCallback()) : null;
        definition.deleteProperty = builder.getDeletePropertyCallback() != null ? new JNIJSCJSObjectDeletePropertyCallback(builder.getDeletePropertyCallback()) : null;
        definition.getPropertyNames = builder.getGetPropertyNamesCallback() != null ? new JNIJSCJSObjectGetPropertyNamesCallback(builder.getGetPropertyNamesCallback()) : null;
        definition.callAsFunction = builder.getCallAsFunctionCallback() != null ? new JNIJSCJSObjectCallAsFunctionCallback(builder.getCallAsFunctionCallback()) : null;
        definition.callAsConstructor = builder.getCallAsConstructorCallback() != null ? new JNIJSCJSObjectCallAsConstructorCallback(builder.getCallAsConstructorCallback()) : null;
        definition.hasInstance = builder.getHasInstanceCallback() != null ? new JNIJSCJSObjectHasInstanceCallback(builder.getHasInstanceCallback()) : null;
        definition.convertToType = builder.getConvertToTypeCallback() != null ? new JNIJSCJSObjectConvertToTypeCallback(builder.getConvertToTypeCallback()) : null;

        return nativeNewClass(definition);
    }

    private static native JSCJSClass nativeNewClass(JNIJSCClassDefinition definition);
}
