package net.gamatron.ujr.platform.jni.impl.javascript;

import net.gamatron.ujr.api.javascript.JavaScriptValueException;
import net.gamatron.ujr.core.platform.abstraction.javascript.*;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;
import net.gamatron.ujr.platform.jni.gc.NativeResource;
import net.gamatron.ujr.core.UltralightJava;

import java.util.Objects;

public abstract class JNIJSCJSContext implements JSCJSContext {
    @NativeAccess
    private long handle;
    @NativeAccess private long identity;

    protected JNIJSCJSContext() {
        throw new RuntimeException("Allocate in native code without calling constructor");
    }

    protected final void invalidateContext() {
        handle = 0;
    }

    protected final void validateContext() {
        UltralightJava.getActiveInstance().validateThread();
        if (handle == 0) throw new IllegalStateException("JavaScript context is closed");
        ObjectCollector.processRound();
    }

    @Override public JSCJSObject makeFunctionWithData(String name,
            net.gamatron.ujr.api.javascript.callbacks.JSObjectCallAsFunctionCallback callback) {
        validateContext();
        return nativeMakeFunctionWithData(name, new net.gamatron.ujr.platform.jni.impl.javascript.callbacks.JNIJSCFunctionCallback(
                java.util.Objects.requireNonNull(callback)));
    }
    private native JSCJSObject nativeMakeFunctionWithData(String name,
            net.gamatron.ujr.platform.jni.impl.javascript.callbacks.JNIJSCFunctionCallback callback);

    @Override public JSCJSObject makeObjectWithProperties(String[] names, JSCJSValue[] values) throws JavaScriptValueException {
        validateContext();
        names = java.util.Objects.requireNonNull(names).clone();
        values = java.util.Objects.requireNonNull(values).clone();
        JNIJSCJSObject.validatePropertyInputs(names, values);
        return nativeMakeObjectWithProperties(names, values);
    }
    private native JSCJSObject nativeMakeObjectWithProperties(String[] names, JSCJSValue[] values);

    @Override
    public JSCJSObject makeTypedError(net.gamatron.ujr.api.javascript.JSErrorType type, String message) {
        validateContext();
        return nativeMakeTypedError(java.util.Objects.requireNonNull(type).ordinal(), message);
    }
    private native JSCJSObject nativeMakeTypedError(int type, String message);

    @Override
    public JSCJSGlobalContext getGlobalContext() {
        validateContext();
        return nativeGetGlobalContext();
    }

    private native JNIJSCJSGlobalContext nativeGetGlobalContext();

    @Override
    public JSCJSContextGroup getGroup() {
        validateContext();
        return nativeGetGroup();
    }

    private native JNIJSCJSContextGroup nativeGetGroup();

    @Override
    public JSCJSObject getGlobalObject() {
        validateContext();
        return nativeGetGlobalObject();
    }

    private native JNIJSCJSObject nativeGetGlobalObject();

    @Override
    public JSCJSValue makeUndefined() {
        validateContext();
        return nativeMakeUndefined();
    }

    private native JNIJSCJSValue nativeMakeUndefined();

    @Override
    public JSCJSValue makeNull() {
        validateContext();
        return nativeMakeNull();
    }

    private native JNIJSCJSValue nativeMakeNull();

    @Override
    public JSCJSValue makeBoolean(boolean value) {
        validateContext();
        return nativeMakeBoolean(value);
    }

    private native JNIJSCJSValue nativeMakeBoolean(boolean value);

    @Override
    public JSCJSValue makeNumber(double value) {
        validateContext();
        return nativeMakeNumber(value);
    }

    private native JNIJSCJSValue nativeMakeNumber(double value);

    @Override
    public JSCJSValue makeString(String value) {
        validateContext();
        return nativeMakeString(value);
    }

    private native JNIJSCJSValue nativeMakeString(String value);

    @Override
    public JSCJSValue makeSymbol(String description) {
        validateContext();
        return nativeMakeSymbol(description);
    }

    private native JNIJSCJSValue nativeMakeSymbol(String description);

    @Override
    public JSCJSValue makeFromJSONString(String jsonValue) {
        validateContext();
        return nativeMakeFromJSONString(jsonValue);
    }

    private native JNIJSCJSValue nativeMakeFromJSONString(String jsonValue);

    @Override
    public JSCJSObject makeObject(JSCJSClass clazz) {
        validateContext();
        validateArgument(clazz);
        return nativeMakeObject(Objects.requireNonNull(clazz));
    }

    private native JNIJSCJSObject nativeMakeObject(JSCJSClass jscjsClass);

    @Override
    public JSCJSObject makeArray(JSCJSValue[] nativeValues) throws JavaScriptValueException {
        validateContext();
        validateArguments(nativeValues);
        return nativeMakeArray(nativeValues);
    }

    private native JNIJSCJSObject nativeMakeArray(JSCJSValue[] nativeValues) throws JavaScriptValueException;

    @Override
    public JSCJSObject makeDate(JSCJSValue[] nativeArguments) throws JavaScriptValueException {
        validateContext();
        validateArguments(nativeArguments);
        return nativeMakeDate(nativeArguments);
    }

    private native JNIJSCJSObject nativeMakeDate(JSCJSValue[] nativeArguments) throws JavaScriptValueException;

    @Override
    public JSCJSObject makeError(JSCJSValue[] nativeArguments) throws JavaScriptValueException {
        validateContext();
        validateArguments(nativeArguments);
        return nativeMakeError(nativeArguments);
    }

    private native JNIJSCJSObject nativeMakeError(JSCJSValue[] nativeArguments) throws JavaScriptValueException;

    @Override
    public JSCJSObject makeRegExp(JSCJSValue[] nativeArguments) throws JavaScriptValueException {
        validateContext();
        validateArguments(nativeArguments);
        return nativeMakeRegExp(nativeArguments);
    }

    private native JNIJSCJSObject nativeMakeRegExp(JSCJSValue[] nativeArguments) throws JavaScriptValueException;

    @Override
    public JSCJSObject makeFunction(String name, String[] parameterNames, String body, String sourceURL, int startingLineNumber) throws JavaScriptValueException {
        validateContext();
        return nativeMakeFunction(name, parameterNames, body, sourceURL, startingLineNumber);
    }

    private native JNIJSCJSObject nativeMakeFunction(String name, String[] parameterNames, String body, String sourceURL, int startingLineNumber) throws JavaScriptValueException;

    @Override
    public JSCJSValue evaluateScript(String script, JSCJSObject thisObject, String sourceURL, int startingLineNumber) throws JavaScriptValueException {
        validateContext();
        validateArgument(thisObject);
        return nativeEvaluateScript(script, thisObject, sourceURL, startingLineNumber);
    }

    private native JNIJSCJSValue nativeEvaluateScript(String script, JSCJSObject thisObject, String sourceURL, int startingLineNumber) throws JavaScriptValueException;

    @Override
    public void checkScriptSyntax(String script, String sourceURL, int startingLineNumber) throws JavaScriptValueException {
        validateContext();
        nativeCheckScriptSyntax(script, sourceURL, startingLineNumber);
    }

    private native void nativeCheckScriptSyntax(String script, String sourceURL, int startingLineNumber) throws JavaScriptValueException;

    @Override
    public void collectGarbage() {
        validateContext();
        nativeCollectGarbage();
    }

    private native void nativeCollectGarbage();

    private static void validateArguments(JSCJSValue[] values) {
        if (values != null) for (JSCJSValue value : values) validateArgument(value);
    }

    private static void validateArgument(Object value) {
        if (value instanceof NativeResource) ((NativeResource) value).validateNativeResource();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof JNIJSCJSContext)) return false;
        JNIJSCJSContext that = (JNIJSCJSContext) o;
        return identity == that.identity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(identity);
    }
}
