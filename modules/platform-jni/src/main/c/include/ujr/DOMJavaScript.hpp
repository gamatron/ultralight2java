#pragma once
#include <Ultralight/CAPI/CAPI_JSValue.h>
#include <Ultralight/CAPI/CAPI_String.h>
#include <Ultralight/String.h>
#include "ujr/util/JniRef.hpp"
#include "ujr/DOMCallbacks.hpp"
#include <vector>
#include <algorithm>

inline std::vector<ULJSValue> dom_js_arguments(const ujr::JniEnv& env, jlongArray array) {
    auto count = env->GetArrayLength(array); ujr::JniException::throw_if_pending(env);
    std::vector<jlong> handles(count);
    if (count) env->GetLongArrayRegion(array, 0, count, handles.data());
    ujr::JniException::throw_if_pending(env);
    std::vector<ULJSValue> result; result.reserve(count);
    for (auto handle : handles) result.push_back(reinterpret_cast<ULJSValue>(handle));
    return result;
}

struct DomJSException {
    ULJSValue value = nullptr;
    ~DomJSException() { if (value) ulDestroyJSValue(value); }
};

struct DomJSValues {
    std::vector<ULJSValue> values;
    explicit DomJSValues(size_t count) : values(count, nullptr) {}
    ~DomJSValues() { for (auto value : values) if (value) ulDestroyJSValue(value); }
    jlongArray transfer(const ujr::JniEnv& env) {
        if (values.size() > static_cast<size_t>(INT32_MAX)) throw std::length_error("Too many JavaScript values");
        std::vector<jlong> handles; handles.reserve(values.size());
        for (auto value : values) handles.push_back(reinterpret_cast<jlong>(value));
        auto result = ujr::JniLocalRef<jlongArray>::wrap(env, env->NewLongArray(static_cast<jsize>(handles.size())));
        ujr::JniException::throw_if_pending(env);
        if (!handles.empty()) env->SetLongArrayRegion(result.get(), 0, static_cast<jsize>(handles.size()), handles.data());
        ujr::JniException::throw_if_pending(env);
        values.clear();
        return result.leak();
    }
};

inline jobject dom_js_details(const ujr::JniEnv& env, ULJSValue exception, const char* class_name, bool nullable) {
    struct Details {
        ULJSErrorDetails value{};
        ~Details() { ulJSErrorDetailsRelease(&value); }
    } details;
    if (!ulJSValueGetErrorDetails(exception, &details.value) && nullable) return nullptr;
    auto string = [&](ULString value) {
        ultralight::String text(value ? ulStringGetData(value) : "", value ? ulStringGetLength(value) : 0);
        return ujr::JniLocalRef<jstring>::from_utf16(env, text.utf16());
    };
    auto message = string(details.value.message), url = string(details.value.source_url), stack = string(details.value.stack);
    auto clazz = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass(class_name));
    ujr::JniException::throw_if_pending(env);
    auto ctor = env->GetMethodID(clazz.get(), "<init>", "(ILjava/lang/String;Ljava/lang/String;JJLjava/lang/String;)V");
    ujr::JniException::throw_if_pending(env);
    auto error = ujr::JniLocalRef<jobject>::wrap(env, env->NewObject(clazz.get(), ctor,
        static_cast<jint>(details.value.type), message.get(), url.get(),
        static_cast<jlong>(details.value.line), static_cast<jlong>(details.value.column), stack.get()));
    ujr::JniException::throw_if_pending(env);
    return error.leak();
}

inline void dom_js_error(const ujr::JniEnv& env, ULJSValue exception) {
    auto error = ujr::JniLocalRef<jobject>::wrap(env, dom_js_details(env, exception, "net/gamatron/ujr/api/dom/DomJSException", false));
    env->Throw(static_cast<jthrowable>(error.get()));
    ujr::JniException::throw_if_pending(env);
}

inline ULJSValue dom_js_function(void* data, ULJSContext context, ULJSValue receiver,
                                const ULJSValue* args, size_t count, ULJSValue* exception) {
    return ujr::jni_callback_guard([&](auto env) -> ULJSValue {
        if (count > static_cast<size_t>(INT32_MAX)) throw std::length_error("Too many JavaScript callback arguments");
        std::vector<jlong> handles; handles.reserve(count);
        for (size_t i = 0; i < count; i++) handles.push_back(reinterpret_cast<jlong>(args[i]));
        auto arguments = ujr::JniLocalRef<jlongArray>::wrap(env, env->NewLongArray(static_cast<jsize>(count))); ujr::JniException::throw_if_pending(env);
        if (count) { env->SetLongArrayRegion(arguments.get(), 0, static_cast<jsize>(count), handles.data()); } ujr::JniException::throw_if_pending(env);
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/platform/jni/dom/JNIDomJSCallbacks")); ujr::JniException::throw_if_pending(env);
        auto method = env->GetStaticMethodID(type.get(), "call", "(Ljava/lang/Object;JJ[J)[J"); ujr::JniException::throw_if_pending(env);
        auto result = ujr::JniLocalRef<jlongArray>::wrap(env, static_cast<jlongArray>(env->CallStaticObjectMethod(type.get(), method,
            static_cast<DomCallback*>(data)->callback.get(), reinterpret_cast<jlong>(context), reinterpret_cast<jlong>(receiver), arguments.get())));
        ujr::JniException::throw_if_pending(env);
        jlong values[2]{};
        env->GetLongArrayRegion(result.get(), 0, 2, values); ujr::JniException::throw_if_pending(env);
        if (exception) *exception = reinterpret_cast<ULJSValue>(values[1]);
        else if (values[1]) ulDestroyJSValue(reinterpret_cast<ULJSValue>(values[1]));
        return reinterpret_cast<ULJSValue>(values[0]);
    });
}

inline void dom_js_callback_failure(ULJSValue result) {
    try { ujr::CallbackFailure::rethrow(); }
    catch (...) { ulDestroyJSValue(result); throw; }
}
inline void dom_js_callback_failure(ULString result) {
    try { ujr::CallbackFailure::rethrow(); }
    catch (...) { ulDestroyString(result); throw; }
}
