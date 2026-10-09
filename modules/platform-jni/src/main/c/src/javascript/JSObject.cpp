#include "ujr/javascript/JSObject.hpp"
#include "net_gamatron_ujr_api_javascript_JSPropertyAttribute_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject.h"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSValue_native_access.hpp"

#include <JavaScriptCore/JSTypedArray.h>
#include <memory>
#include <vector>

#include "ujr/javascript/JniJavaScriptValueException.hpp"
#include "ujr/javascript/JSContext.hpp"
#include "ujr/javascript/JSString.hpp"
#include "ujr/javascript/JSUtil.hpp"
#include "ujr/javascript/JSBulk.hpp"
#include "ujr/javascript/JSValue.hpp"
#include "ujr/util/JniEntryGuard.hpp"

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeGetPrototype(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        auto prototype = JSObjectGetPrototype(context, object);
        return ujr::JSValue::wrap(env, context, prototype).leak();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeSetPrototype(
    JNIEnv *env, jobject self, jobject prototype
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        auto prototype_value = reinterpret_cast<JSValueRef>(JNIJSCJSValue::HANDLE.get(env, prototype));

        JSObjectSetPrototype(context, object, prototype_value);
    });
}

JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeHasProperty(
    JNIEnv *env, jobject self, jstring name
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;

        auto j_name = env.wrap_argument(name);

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        auto name_string = ujr::JSString::from_java(env, j_name);
        auto result = JSObjectHasProperty(context, object, name_string);
        JSStringRelease(name_string);

        return result;
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeGetProperty(
    JNIEnv *env, jobject self, jstring name
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;

        auto j_name = env.wrap_argument(name);

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        JSValueRef exception = nullptr;

        auto name_string = ujr::JSString::from_java(env, j_name);
        auto result = JSObjectGetProperty(context, object, name_string, &exception);
        JSStringRelease(name_string);

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);

        return ujr::JSValue::wrap(env, context, result).leak();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeSetProperty(
    JNIEnv *env, jobject self, jstring name, jobject value, jobjectArray attributes
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;

        auto j_name = env.wrap_argument(name);
        auto j_value = env.wrap_argument(value);
        auto j_attributes = env.wrap_argument(attributes);

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        JSValueRef exception = nullptr;

        auto name_string = ujr::JSString::from_java(env, j_name);
        auto value_value = reinterpret_cast<JSValueRef>(JNIJSCJSValue::HANDLE.get(env, j_value));
        auto js_attributes = ujr::JSUtil::property_attributes_to_js(env, j_attributes);

        JSObjectSetProperty(context, object, name_string, value_value, js_attributes, &exception);
        JSStringRelease(name_string);

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);
    });
}

JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeDeleteProperty(
    JNIEnv *env, jobject self, jstring name
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;

        auto j_name = env.wrap_argument(name);

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        JSValueRef exception = nullptr;

        auto name_string = ujr::JSString::from_java(env, j_name);
        auto result = JSObjectDeleteProperty(context, object, name_string, &exception);
        JSStringRelease(name_string);

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);

        return result;
    });
}

JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeHasPropertyForKey(
    JNIEnv *env, jobject self, jobject key
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;

        auto j_key = env.wrap_argument(key);

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        auto key_value = reinterpret_cast<JSValueRef>(JNIJSCJSValue::HANDLE.get(env, j_key));

        JSValueRef exception = nullptr;
        auto result = JSObjectHasPropertyForKey(context, object, key_value, &exception);

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);

        return result;
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeGetPropertyForKey(
    JNIEnv *env, jobject self, jobject key
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;

        auto j_key = env.wrap_argument(key);

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        auto key_value = reinterpret_cast<JSValueRef>(JNIJSCJSValue::HANDLE.get(env, j_key));

        JSValueRef exception = nullptr;
        auto result = JSObjectGetPropertyForKey(context, object, key_value, &exception);

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);

        return ujr::JSValue::wrap(env, context, result).leak();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeSetPropertyForKey(
    JNIEnv *env, jobject self, jobject key, jobject value, jobjectArray attributes
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;

        auto j_key = env.wrap_argument(key);
        auto j_value = env.wrap_argument(value);
        auto j_attributes = env.wrap_argument(attributes);

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        auto key_value = reinterpret_cast<JSValueRef>(JNIJSCJSValue::HANDLE.get(env, j_key));
        auto value_value = reinterpret_cast<JSValueRef>(JNIJSCJSValue::HANDLE.get(env, j_value));
        auto js_attributes = ujr::JSUtil::property_attributes_to_js(env, j_attributes);

        JSValueRef exception = nullptr;
        JSObjectSetPropertyForKey(context, object, key_value, value_value, js_attributes, &exception);

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);
    });
}

JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeDeletePropertyForKey(
    JNIEnv *env, jobject self, jobject key
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;

        auto j_key = env.wrap_argument(key);

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        auto key_value = reinterpret_cast<JSValueRef>(JNIJSCJSValue::HANDLE.get(env, j_key));

        JSValueRef exception = nullptr;
        auto result = JSObjectDeletePropertyForKey(context, object, key_value, &exception);

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);

        return result;
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeGetPropertyAtIndex(
    JNIEnv *env, jobject self, jint index
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        JSValueRef exception = nullptr;
        auto result = JSObjectGetPropertyAtIndex(context, object, index, &exception);

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);

        return ujr::JSValue::wrap(env, context, result).leak();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeSetPropertyAtIndex(
    JNIEnv *env, jobject self, jint index, jobject value
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;

        auto j_value = env.wrap_argument(value);

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        auto value_value = reinterpret_cast<JSValueRef>(JNIJSCJSValue::HANDLE.get(env, j_value));

        JSValueRef exception = nullptr;
        JSObjectSetPropertyAtIndex(context, object, index, value_value, &exception);

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeIsFunction(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        return JSObjectIsFunction(context, object);
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeCallAsFunction(
    JNIEnv *env, jobject self, jobject this_object, jobjectArray arguments
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSObject;
        using ujr::native_access::JNIJSCJSValue;

        auto j_this_object = env.wrap_argument(this_object);
        auto j_arguments = env.wrap_argument(arguments);

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        auto this_object_value = j_this_object.is_valid()
            ? reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, j_this_object))
            : nullptr;
        auto js_arguments = ujr::JSUtil::value_array_to_vector(env, j_arguments);

        JSValueRef exception = nullptr;
        auto result = JSObjectCallAsFunction(
            context,
            object,
            this_object_value,
            js_arguments.size(),
            js_arguments.size() > 0 ? js_arguments.data() : nullptr,
            &exception
        );

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);

        return ujr::JSValue::wrap(env, context, result).leak();
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeIsConstructor(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        return JSObjectIsConstructor(context, object);
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeCallAsConstructor(
    JNIEnv *env, jobject self, jobjectArray arguments
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSObject;
        using ujr::native_access::JNIJSCJSValue;

        auto j_arguments = env.wrap_argument(arguments);

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        auto js_arguments = ujr::JSUtil::value_array_to_vector(env, j_arguments);

        JSValueRef exception = nullptr;
        auto result = JSObjectCallAsConstructor(
            context,
            object,
            js_arguments.size(),
            js_arguments.size() > 0 ? js_arguments.data() : nullptr,
            &exception
        );

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);

        return ujr::JSValue::wrap(env, context, result).leak();
    });
}

JNIEXPORT jobjectArray JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeGetPropertyNames(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSObject;
        using ujr::native_access::JNIJSCJSValue;

        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));

        JSPropertyNameArrayRef property_names = JSObjectCopyPropertyNames(context, object);
        size_t count = JSPropertyNameArrayGetCount(property_names);

        auto result = env->NewObjectArray(static_cast<jsize>(count), env->FindClass("java/lang/String"), nullptr);

        for (size_t i = 0; i < count; i++) {
            auto property_name = JSPropertyNameArrayGetNameAtIndex(property_names, i);
            auto j_property_name = ujr::JSString::to_java(env, property_name);

            env->SetObjectArrayElement(result, static_cast<jsize>(i), j_property_name);
        }

        JSPropertyNameArrayRelease(property_names);

        return result;
    });
}

namespace ujr {
    JniLocalRef<jobject> JSObject::wrap(const JniEnv &env, JSContextRef context, JSObjectRef value) {
        using native_access::JNIJSCJSObject;
        using native_access::JNIJSCJSValue;

        if (!value) {
            return JniLocalRef<jobject>::null(env);
        }

        JSGlobalContextRef global_ctx = context ? JSContextGetGlobalContext(context) : nullptr;
        if (global_ctx) {
            JSGlobalContextRetain(global_ctx);
            JSValueProtect(global_ctx, value);
        }
        try {
            auto j_value = JNIJSCJSObject::CLAZZ.alloc_object(env);
            JNIJSCJSValue::HANDLE.set(env, j_value, reinterpret_cast<jlong>(value));
            if (global_ctx) {
                JNIJSCJSValue::CONTEXT.set(env, j_value, reinterpret_cast<jlong>(global_ctx));
                auto collector = std::make_unique<JSValueCollector>(global_ctx, value);
                JNIJSCJSValue::COLLECTOR.set(env, j_value, reinterpret_cast<jlong>(collector.get()));
                GCSupport::attach_collector(env, j_value, collector.get());
                collector.release();
            }
            return j_value;
        } catch (...) {
            if (global_ctx) {
                JSValueUnprotect(global_ctx, value);
                JSGlobalContextRelease(global_ctx);
            }
            throw;
        }
    }
} // namespace ujr

JNIEXPORT jint JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeGetPromiseStatus(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;
        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));
        JSPromiseStatus status = kJSPromiseStatus_Pending;
        return JSPromiseGetStatus(context, object, &status) ? static_cast<jint>(status) : -1;
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeGetPromiseResult(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;
        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));
        return ujr::JSValue::wrap(env, context, JSPromiseGetResult(context, object)).leak();
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeMarkPromiseAsHandled(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;
        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));
        return JSPromiseMarkAsHandled(context, object);
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeSetExternalMemoryHint(JNIEnv *env, jobject self, jlong bytes) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;
        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));
        return JSObjectSetExternalMemoryHint(context, object, static_cast<size_t>(bytes));
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeIsArrayBufferDetached(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;
        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));
        return JSArrayBufferIsDetached(context, object);
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeDetachArrayBuffer(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;
        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));
        JSValueRef exception = nullptr;
        bool result = JSArrayBufferDetach(context, object, &exception);
        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);
        return result;
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeFreeze(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;
        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));
        JSValueRef exception = nullptr;
        bool result = JSObjectFreeze(context, object, &exception);
        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);
        return result;
    });
}

JNIEXPORT jobjectArray JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeGetProperties(JNIEnv *env, jobject self, jobjectArray names) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;
        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));
        JSValueRef exception = nullptr;
        ujr::UTF8PropertyNames properties(env, names);
        std::vector<JSValueRef> values(properties.pointers.size(), nullptr);
        bool success = JSObjectGetPropertiesUTF8(context, object, properties.pointers.data(), values.size(), values.data(), &exception);
        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);
        if (!success) throw std::runtime_error("JavaScriptCore could not get properties");
        return ujr::wrap_js_values(env, context, values).leak();
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeSetProperties(JNIEnv *env, jobject self, jobjectArray names, jobjectArray input_values, jobjectArray attributes) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;
        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));
        JSValueRef exception = nullptr;
        ujr::UTF8PropertyNames properties(env, names);
        auto values = ujr::checked_js_values(env, context, input_values);
        auto flags = ujr::JSUtil::property_attributes_to_js(env, env.wrap_argument(attributes));
        bool success = JSObjectSetPropertiesUTF8(context, object, properties.pointers.data(), values.data(), values.size(), flags, &exception);
        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);
        return success;
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeDefineProperty(JNIEnv *env, jobject self, jstring name, jobject value, jobjectArray attributes) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;
        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));
        JSValueRef exception = nullptr;
        ujr::JSStringHolder string(ujr::JSString::from_java(env, env.wrap_argument(name)));
        auto utf8 = ujr::JSString::to_cpp(string);
        auto native_value = ujr::checked_js_value(env, context, value);
        auto flags = ujr::JSUtil::property_attributes_to_js(env, env.wrap_argument(attributes));
        bool success = JSObjectDefinePropertyUTF8(context, object, utf8.c_str(), native_value, flags, &exception);
        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);
        return success;
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeDefineAccessor(JNIEnv *env, jobject self, jstring name, jobject getter, jobject setter, jobjectArray attributes) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;
        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));
        JSValueRef exception = nullptr;
        ujr::JSStringHolder string(ujr::JSString::from_java(env, env.wrap_argument(name)));
        auto utf8 = ujr::JSString::to_cpp(string);
        auto native_getter = const_cast<JSObjectRef>(ujr::checked_js_value(env, context, getter));
        auto native_setter = const_cast<JSObjectRef>(ujr::checked_js_value(env, context, setter));
        auto flags = ujr::JSUtil::property_attributes_to_js(env, env.wrap_argument(attributes));
        bool success = JSObjectDefineAccessorUTF8(context, object, utf8.c_str(), native_getter, native_setter, flags, &exception);
        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);
        return success;
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_nativeGetOwnEntries(JNIEnv *env, jobject self, jlong start, jint capacity) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSValue;
        auto object = reinterpret_cast<JSObjectRef>(JNIJSCJSValue::HANDLE.get(env, self));
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, self));
        JSValueRef exception = nullptr;
        ujr::OwnedJSStrings names(static_cast<size_t>(capacity));
        std::vector<JSValueRef> values(static_cast<size_t>(capacity), nullptr);
        size_t count = 0;
        bool success = JSObjectGetOwnEntriesUTF8(context, object, static_cast<size_t>(start), names.values.data(),
                values.data(), values.size(), &count, &exception);
        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);
        if (!success) throw std::runtime_error("JavaScriptCore could not enumerate own entries");
        size_t size = count > static_cast<size_t>(start) ? std::min(values.size(), count - static_cast<size_t>(start)) : 0;
        values.resize(size);
        ujr::ProtectedJSValues protection(context, values);
        static ujr::JniClass<"java/lang/String"> string_class;
        static ujr::JniClass<"java/lang/String", jobjectArray, 1> string_array_class;
        static ujr::JniClass<"net/gamatron/ujr/core/platform/abstraction/javascript/JSCJSValue", jobjectArray, 1> value_array_class;
        static ujr::JniClass<"net/gamatron/ujr/core/platform/abstraction/javascript/JSCOwnEntries"> result_class;
        static ujr::JniConstructor<decltype(result_class), decltype(string_array_class), decltype(value_array_class), jlong> constructor(result_class);
        auto j_names = ujr::JniLocalRef<jobjectArray>::wrap(env, env->NewObjectArray(static_cast<jsize>(size), string_class.get(env), nullptr));
        ujr::JniExceptionCheck::throw_if_pending(env);
        for (size_t i = 0; i < size; ++i) {
            auto name = ujr::JSString::to_java(env, names.values[i]);
            env->SetObjectArrayElement(j_names, static_cast<jsize>(i), name);
            ujr::JniExceptionCheck::throw_if_pending(env);
        }
        auto j_values = ujr::wrap_js_values(env, context, values);
        return constructor.invoke(env, j_names, j_values, static_cast<jlong>(count)).leak();
    });
}
