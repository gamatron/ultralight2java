package net.gamatron.ujr.platform.jni.impl.javascript;

import net.gamatron.ujr.api.javascript.JSPropertyAttribute;
import net.gamatron.ujr.api.javascript.JavaScriptValueException;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSObject;
import net.gamatron.ujr.core.platform.abstraction.javascript.JSCJSValue;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@NativeAccess
public class JNIJSCJSObject extends JNIJSCJSValue implements JSCJSObject {
    static void validateUTF8Name(String name) {
        java.util.Objects.requireNonNull(name, "Property name");
        if (name.indexOf('\0') >= 0) throw new IllegalArgumentException("UTF-8 property names cannot contain NUL");
    }
    static void validatePropertyInputs(String[] names, JSCJSValue[] values) {
        java.util.Objects.requireNonNull(names, "Property names");
        for (var name : names) validateUTF8Name(name);
        if (values != null) {
            if (names.length != values.length) throw new IllegalArgumentException("Names and values must have equal lengths");
            for (var value : values) validateArgument(java.util.Objects.requireNonNull(value, "Property value"));
        }
    }
    private static JSPropertyAttribute[] attributeArray(Set<JSPropertyAttribute> attributes) {
        return attributes == null ? null : attributes.toArray(new JSPropertyAttribute[0]);
    }
    @Override public JSCJSValue[] getProperties(String[] names) throws JavaScriptValueException {
        validateContext();
        names = java.util.Objects.requireNonNull(names).clone();
        validatePropertyInputs(names, null);
        return nativeGetProperties(names);
    }
    private native JSCJSValue[] nativeGetProperties(String[] names);

    @Override public boolean setProperties(String[] names, JSCJSValue[] values, Set<JSPropertyAttribute> attributes) throws JavaScriptValueException {
        validateContext();
        names = java.util.Objects.requireNonNull(names).clone();
        values = java.util.Objects.requireNonNull(values).clone();
        validatePropertyInputs(names, values);
        return nativeSetProperties(names, values, attributeArray(attributes));
    }
    private native boolean nativeSetProperties(String[] names, JSCJSValue[] values, JSPropertyAttribute[] attributes);

    @Override public net.gamatron.ujr.core.platform.abstraction.javascript.JSCOwnEntries getOwnEntries(long start, int capacity) throws JavaScriptValueException {
        validateContext();
        if (start < 0 || capacity < 0) throw new IllegalArgumentException("Entry window must not be negative");
        return nativeGetOwnEntries(start, capacity);
    }
    private native net.gamatron.ujr.core.platform.abstraction.javascript.JSCOwnEntries nativeGetOwnEntries(long start, int capacity);

    @Override public boolean defineProperty(String name, JSCJSValue value, Set<JSPropertyAttribute> attributes) throws JavaScriptValueException {
        validateContext();
        validateUTF8Name(name);
        validateArgument(value);
        return nativeDefineProperty(name, value, attributeArray(attributes));
    }
    private native boolean nativeDefineProperty(String name, JSCJSValue value, JSPropertyAttribute[] attributes);

    @Override public boolean defineAccessor(String name, JSCJSObject getter, JSCJSObject setter, Set<JSPropertyAttribute> attributes) throws JavaScriptValueException {
        validateContext();
        validateUTF8Name(name);
        if (getter == null && setter == null) throw new IllegalArgumentException("An accessor needs a getter or setter");
        validateArgument(getter);
        validateArgument(setter);
        return nativeDefineAccessor(name, getter, setter, attributeArray(attributes));
    }
    private native boolean nativeDefineAccessor(String name, JSCJSObject getter, JSCJSObject setter, JSPropertyAttribute[] attributes);

    @Override
    public net.gamatron.ujr.api.javascript.JSPromiseStatus getPromiseStatus() {
        validateContext();
        int status = nativeGetPromiseStatus();
        return status < 0 ? null : net.gamatron.ujr.api.javascript.JSPromiseStatus.values()[status];
    }
    private native int nativeGetPromiseStatus();

    @Override
    public JSCJSValue getPromiseResult() {
        validateContext();
        return nativeGetPromiseResult();
    }
    private native JSCJSValue nativeGetPromiseResult();

    @Override
    public boolean setExternalMemoryHint(long bytes) {
        validateContext();
        if (bytes < 0) throw new IllegalArgumentException("External memory size must not be negative");
        return nativeSetExternalMemoryHint(bytes);
    }
    private native boolean nativeSetExternalMemoryHint(long bytes);

    @Override
    public boolean markPromiseAsHandled() {
        validateContext();
        return nativeMarkPromiseAsHandled();
    }
    private native boolean nativeMarkPromiseAsHandled();

    @Override
    public boolean freeze() throws JavaScriptValueException {
        validateContext();
        return nativeFreeze();
    }
    private native boolean nativeFreeze();

    @Override
    public boolean detachArrayBuffer() throws JavaScriptValueException {
        validateContext();
        return nativeDetachArrayBuffer();
    }
    private native boolean nativeDetachArrayBuffer();

    @Override
    public boolean isArrayBufferDetached() {
        validateContext();
        return nativeIsArrayBufferDetached();
    }
    private native boolean nativeIsArrayBufferDetached();

    @Override
    public JSCJSValue getPrototype() {
        validateContext();
        return nativeGetPrototype();
    }

    private native JSCJSValue nativeGetPrototype();

    @Override
    public void setPrototype(JSCJSValue value) {
        validateContext();
        validateArgument(value);
        nativeSetPrototype(value);
    }

    private native void nativeSetPrototype(JSCJSValue value);

    @Override
    public boolean hasProperty(String name) {
        validateContext();
        return nativeHasProperty(name);
    }

    private native boolean nativeHasProperty(String name);

    @Override
    public JSCJSValue getProperty(String name) throws JavaScriptValueException {
        validateContext();
        return nativeGetProperty(name);
    }

    private native JSCJSValue nativeGetProperty(String name) throws JavaScriptValueException;

    @Override
    public void setProperty(String name, JSCJSValue value, Set<JSPropertyAttribute> attributes) throws JavaScriptValueException {
        validateContext();
        validateArgument(value);
        JSPropertyAttribute[] nativeAttributes = attributes != null ? attributes.toArray(new JSPropertyAttribute[0]) : null;
        nativeSetProperty(name, value, nativeAttributes);
    }

    private native void nativeSetProperty(String name, JSCJSValue value, JSPropertyAttribute[] attributes) throws JavaScriptValueException;

    @Override
    public boolean deleteProperty(String name) throws JavaScriptValueException {
        validateContext();
        return nativeDeleteProperty(name);
    }

    private native boolean nativeDeleteProperty(String name) throws JavaScriptValueException;

    @Override
    public boolean hasPropertyForKey(JSCJSValue value) throws JavaScriptValueException {
        validateContext();
        validateArgument(value);
        return nativeHasPropertyForKey(value);
    }

    private native boolean nativeHasPropertyForKey(JSCJSValue value) throws JavaScriptValueException;

    @Override
    public JSCJSValue getPropertyForKey(JSCJSValue value) throws JavaScriptValueException {
        validateContext();
        validateArgument(value);
        return nativeGetPropertyForKey(value);
    }

    private native JSCJSValue nativeGetPropertyForKey(JSCJSValue value) throws JavaScriptValueException;

    @Override
    public void setPropertyForKey(JSCJSValue key, JSCJSValue value, Set<JSPropertyAttribute> attributes) throws JavaScriptValueException {
        validateContext();
        validateArgument(key);
        validateArgument(value);
        nativeSetPropertyForKey(key, value, attributes.toArray(new JSPropertyAttribute[0]));
    }

    private native void nativeSetPropertyForKey(JSCJSValue key, JSCJSValue value, JSPropertyAttribute[] attributes) throws JavaScriptValueException;

    @Override
    public boolean deletePropertyForKey(JSCJSValue value) throws JavaScriptValueException {
        validateContext();
        validateArgument(value);
        return nativeDeletePropertyForKey(value);
    }

    private native boolean nativeDeletePropertyForKey(JSCJSValue value) throws JavaScriptValueException;

    @Override
    public JSCJSValue getPropertyAtIndex(int index) throws JavaScriptValueException {
        validateContext();
        return nativeGetPropertyAtIndex(index);
    }

    private native JSCJSValue nativeGetPropertyAtIndex(int index) throws JavaScriptValueException;

    @Override
    public void setPropertyAtIndex(int index, JSCJSValue value) throws JavaScriptValueException {
        validateContext();
        validateArgument(value);
        nativeSetPropertyAtIndex(index, value);
    }

    private native void nativeSetPropertyAtIndex(int index, JSCJSValue value) throws JavaScriptValueException;

    @Override
    public boolean isFunction() {
        validateContext();
        return nativeIsFunction();
    }

    private native boolean nativeIsFunction();

    @Override
    public JSCJSValue callAsFunction(JSCJSObject thisObject, JSCJSValue[] arguments) throws JavaScriptValueException {
        validateContext();
        validateArgument(thisObject);
        if (arguments != null) for (JSCJSValue argument : arguments) validateArgument(argument);
        return nativeCallAsFunction(thisObject, arguments);
    }

    private native JSCJSValue nativeCallAsFunction(JSCJSValue thisObject, JSCJSValue[] arguments) throws JavaScriptValueException;

    @Override
    public boolean isConstructor() {
        validateContext();
        return nativeIsConstructor();
    }

    private native boolean nativeIsConstructor();

    @Override
    public JSCJSValue callAsConstructor(JSCJSValue[] arguments) throws JavaScriptValueException {
        validateContext();
        if (arguments != null) for (JSCJSValue argument : arguments) validateArgument(argument);
        return nativeCallAsConstructor(arguments);
    }

    private native JSCJSValue nativeCallAsConstructor(JSCJSValue[] arguments) throws JavaScriptValueException;

    @Override
    public List<String> getPropertyNames() {
        validateContext();
        return Collections.unmodifiableList(Arrays.asList(nativeGetPropertyNames()));
    }

    private native String[] nativeGetPropertyNames();
}
