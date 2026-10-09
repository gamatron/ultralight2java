package net.gamatron.ujr.core.platform.abstraction.javascript;

import net.gamatron.ujr.api.javascript.JSObject;
import net.gamatron.ujr.api.javascript.JSPropertyAttribute;
import net.gamatron.ujr.api.javascript.JSValue;
import net.gamatron.ujr.api.javascript.JavaScriptValueException;

import java.util.List;
import java.util.Set;

public interface JSCJSObject extends JSCJSValue {
    default JSCJSValue[] getProperties(String[] names) throws JavaScriptValueException { throw new UnsupportedOperationException(); }
    default boolean setProperties(String[] names, JSCJSValue[] values, Set<JSPropertyAttribute> attributes) throws JavaScriptValueException {
        throw new UnsupportedOperationException();
    }
    default JSCOwnEntries getOwnEntries(long start, int capacity) throws JavaScriptValueException { throw new UnsupportedOperationException(); }
    default boolean defineProperty(String name, JSCJSValue value, Set<JSPropertyAttribute> attributes) throws JavaScriptValueException {
        throw new UnsupportedOperationException();
    }
    default boolean defineAccessor(String name, JSCJSObject getter, JSCJSObject setter, Set<JSPropertyAttribute> attributes) throws JavaScriptValueException {
        throw new UnsupportedOperationException();
    }

    default net.gamatron.ujr.api.javascript.JSPromiseStatus getPromiseStatus() { throw new UnsupportedOperationException(); }
    default JSCJSValue getPromiseResult() { throw new UnsupportedOperationException(); }
    default boolean markPromiseAsHandled() { throw new UnsupportedOperationException(); }
    default boolean freeze() throws JavaScriptValueException { throw new UnsupportedOperationException(); }
    default boolean setExternalMemoryHint(long bytes) { throw new UnsupportedOperationException(); }
    default boolean detachArrayBuffer() throws JavaScriptValueException { throw new UnsupportedOperationException(); }
    default boolean isArrayBufferDetached() { throw new UnsupportedOperationException(); }

    JSCJSValue getPrototype();

    void setPrototype(JSCJSValue value);

    boolean hasProperty(String name);

    JSCJSValue getProperty(String name) throws JavaScriptValueException;

    void setProperty(String name, JSCJSValue value, Set<JSPropertyAttribute> attributes) throws JavaScriptValueException;

    boolean deleteProperty(String name) throws JavaScriptValueException;

    boolean hasPropertyForKey(JSCJSValue value) throws JavaScriptValueException;

    JSCJSValue getPropertyForKey(JSCJSValue value) throws JavaScriptValueException;

    void setPropertyForKey(JSCJSValue key, JSCJSValue value, Set<JSPropertyAttribute> attributes) throws JavaScriptValueException;

    boolean deletePropertyForKey(JSCJSValue value) throws JavaScriptValueException;

    JSCJSValue getPropertyAtIndex(int index) throws JavaScriptValueException;

    void setPropertyAtIndex(int index, JSCJSValue value) throws JavaScriptValueException;

    boolean isFunction();

    JSCJSValue callAsFunction(JSCJSObject thisObject, JSCJSValue[] arguments) throws JavaScriptValueException;

    boolean isConstructor();

    JSCJSValue callAsConstructor(JSCJSValue[] arguments) throws JavaScriptValueException;

    List<String> getPropertyNames();
}
