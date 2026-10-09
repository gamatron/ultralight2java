#pragma once

#include "ujr/javascript/JSString.hpp"
#include "ujr/javascript/JSValue.hpp"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSValue_native_access.hpp"
#include <JavaScriptCore/JavaScript.h>
#include <vector>
#include <limits>
#include <stdexcept>

namespace ujr {
    inline JSValueRef checked_js_value(const JniEnv &env, JSContextRef context, jobject value) {
        using native_access::JNIJSCJSValue;
        if (!value) return nullptr;
        if (!env->IsInstanceOf(value, JNIJSCJSValue::CLAZZ.get(env)))
            throw std::invalid_argument("Value is not a JNI JavaScript value");
        auto other = reinterpret_cast<JSContextRef>(JNIJSCJSValue::CONTEXT.get(env, value));
        auto handle = reinterpret_cast<JSValueRef>(JNIJSCJSValue::HANDLE.get(env, value));
        if (!other || !handle || JSContextGetGroup(context) != JSContextGetGroup(other))
            throw std::invalid_argument("Value is closed or belongs to a different JavaScript context group");
        return handle;
    }
    inline std::vector<JSValueRef> checked_js_values(const JniEnv &env, JSContextRef context, jobjectArray values) {
        std::vector<JSValueRef> result;
        jsize count = env->GetArrayLength(values);
        result.reserve(count);
        for (jsize i = 0; i < count; ++i) {
            auto value = JniLocalRef<jobject>::wrap(env, env->GetObjectArrayElement(values, i));
            JniExceptionCheck::throw_if_pending(env);
            result.push_back(checked_js_value(env, context, value));
        }
        return result;
    }
    struct UTF8PropertyNames {
        std::vector<std::string> strings;
        std::vector<const char *> pointers;
        UTF8PropertyNames(const JniEnv &env, jobjectArray names) {
            jsize count = env->GetArrayLength(names);
            strings.reserve(count);
            pointers.reserve(count);
            for (jsize i = 0; i < count; ++i) {
                auto name = JniLocalRef<jstring>::wrap(env, static_cast<jstring>(env->GetObjectArrayElement(names, i)));
                JniExceptionCheck::throw_if_pending(env);
                JSStringHolder string(JSString::from_java(env, name));
                strings.push_back(JSString::to_cpp(string));
            }
            for (auto &string : strings) pointers.push_back(string.c_str());
        }
    };
    struct ProtectedJSValues {
        JSContextRef context;
        const std::vector<JSValueRef> &values;
        ProtectedJSValues(JSContextRef context, const std::vector<JSValueRef> &values) : context(context), values(values) {
            for (auto value : values) if (value) JSValueProtect(context, value);
        }
        ~ProtectedJSValues() { for (auto value : values) if (value) JSValueUnprotect(context, value); }
    };
    inline JniLocalRef<jobjectArray> wrap_js_values(const JniEnv &env, JSContextRef context, const std::vector<JSValueRef> &values) {
        ProtectedJSValues protection(context, values);
        if (values.size() > static_cast<size_t>(std::numeric_limits<jsize>::max()))
            throw std::length_error("Too many JavaScript values for a Java array");
        auto result = JniLocalRef<jobjectArray>::wrap(env, env->NewObjectArray(static_cast<jsize>(values.size()),
                native_access::JNIJSCJSValue::CLAZZ.get(env), nullptr));
        JniExceptionCheck::throw_if_pending(env);
        for (size_t i = 0; i < values.size(); ++i) {
            auto value = JSValue::wrap(env, context, values[i]);
            env->SetObjectArrayElement(result, static_cast<jsize>(i), value);
            JniExceptionCheck::throw_if_pending(env);
        }
        return result;
    }
    struct OwnedJSStrings {
        std::vector<JSStringRef> values;
        explicit OwnedJSStrings(size_t count) : values(count, nullptr) {}
        ~OwnedJSStrings() { for (auto value : values) if (value) JSStringRelease(value); }
    };
}
