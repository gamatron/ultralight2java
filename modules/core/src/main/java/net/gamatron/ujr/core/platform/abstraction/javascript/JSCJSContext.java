package net.gamatron.ujr.core.platform.abstraction.javascript;

import net.gamatron.ujr.api.javascript.JavaScriptValueException;

public interface JSCJSContext extends AutoCloseable {
    default JSCJSObject makeFunctionWithData(String name,
            net.gamatron.ujr.api.javascript.callbacks.JSObjectCallAsFunctionCallback callback) {
        throw new UnsupportedOperationException();
    }

    default JSCJSObject makeObjectWithProperties(String[] names, JSCJSValue[] values) throws JavaScriptValueException {
        throw new UnsupportedOperationException();
    }

    default JSCJSObject makeTypedError(net.gamatron.ujr.api.javascript.JSErrorType type, String message) {
        throw new UnsupportedOperationException();
    }

    JSCJSGlobalContext getGlobalContext();

    JSCJSContextGroup getGroup();

    JSCJSObject getGlobalObject();

    JSCJSValue makeUndefined();

    JSCJSValue makeNull();

    JSCJSValue makeBoolean(boolean value);

    JSCJSValue makeNumber(double value);

    JSCJSValue makeString(String value);

    JSCJSValue makeSymbol(String description);

    JSCJSValue makeFromJSONString(String jsonValue);

    JSCJSObject makeObject(JSCJSClass jscjsClass);

    JSCJSObject makeArray(JSCJSValue[] nativeValues) throws JavaScriptValueException;

    JSCJSObject makeDate(JSCJSValue[] nativeArguments) throws JavaScriptValueException;

    JSCJSObject makeError(JSCJSValue[] nativeArguments) throws JavaScriptValueException;

    JSCJSObject makeRegExp(JSCJSValue[] nativeArguments) throws JavaScriptValueException;

    JSCJSObject makeFunction(String name, String[] parameterNames, String body, String sourceURL, int startingLineNumber) throws JavaScriptValueException;

    JSCJSValue evaluateScript(String script, JSCJSObject thisObject, String sourceURL, int startingLineNumber) throws JavaScriptValueException;

    void checkScriptSyntax(String script, String sourceURL, int startingLineNumber) throws JavaScriptValueException;

    void collectGarbage();

    @Override
    void close();
}
