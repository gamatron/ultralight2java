#pragma once
#include <Ultralight/CAPI/CAPI_JSAPI.h>
#include "ujr/DOMJavaScript.hpp"

inline ultralight::String8 dom_js_api_string(ujr::JniEnv env, jstring value, const char* name) {
    auto text = ultralight::String(env.wrap_argument(value).require_non_null_argument(name).to_utf16()).utf8();
    if (text.length() && std::memchr(text.data(), 0, text.length())) throw std::invalid_argument("Embedded NUL in JSAPI string");
    return text;
}
inline bool dom_js_api_filter(void* data, const ULJSAPIInjectionRequest* request) {
    return ujr::jni_callback_guard([&](auto env) {
        auto callback = static_cast<DomCallback*>(data)->callback.get();
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->GetObjectClass(callback)); ujr::JniException::throw_if_pending(env);
        auto method = env->GetMethodID(type.get(), "filter", "(JLjava/lang/String;ZZ)Z"); ujr::JniException::throw_if_pending(env);
        auto origin = ujr::JniLocalRef<jstring>::from_utf16(env, ultralight::String(request->origin ? request->origin : "").utf16());
        auto result = env->CallBooleanMethod(callback, method, reinterpret_cast<jlong>(request->api), origin.get(), static_cast<jboolean>(request->is_main_frame), static_cast<jboolean>(request->rules_allow)); ujr::JniException::throw_if_pending(env);
        return result == JNI_TRUE;
    });
}
inline ULJSValue dom_js_context_result(void* data, ULJSContext context, ULJSValue* exception, const char* callback_method) {
    return ujr::jni_callback_guard([&](auto env) -> ULJSValue {
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/platform/jni/dom/JNIDomJSCallbacks")); ujr::JniException::throw_if_pending(env);
        auto method = env->GetStaticMethodID(type.get(), callback_method, "(Ljava/lang/Object;J)[J"); ujr::JniException::throw_if_pending(env);
        auto result = ujr::JniLocalRef<jlongArray>::wrap(env, static_cast<jlongArray>(env->CallStaticObjectMethod(type.get(), method,
            static_cast<DomCallback*>(data)->callback.get(), reinterpret_cast<jlong>(context)))); ujr::JniException::throw_if_pending(env);
        jlong values[2]{}; env->GetLongArrayRegion(result.get(), 0, 2, values); ujr::JniException::throw_if_pending(env);
        if (exception) *exception = reinterpret_cast<ULJSValue>(values[1]);
        else if (values[1]) ulDestroyJSValue(reinterpret_cast<ULJSValue>(values[1]));
        return reinterpret_cast<ULJSValue>(values[0]);
    });
}
inline ULJSValue dom_js_complete(void* data, ULJSContext context, ULJSValue* exception) {
    return dom_js_context_result(data, context, exception, "complete");
}
inline ULJSValue dom_js_property_get(void* data, ULJSContext context, ULJSValue* exception) {
    return dom_js_context_result(data, context, exception, "propertyGet");
}
inline bool dom_js_property_set(void* data, ULJSContext context, ULJSValue value, ULJSValue* exception) {
    return ujr::jni_callback_guard([&](auto env) {
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/platform/jni/dom/JNIDomJSCallbacks")); ujr::JniException::throw_if_pending(env);
        auto method = env->GetStaticMethodID(type.get(), "propertySet", "(Ljava/lang/Object;JJ)[J"); ujr::JniException::throw_if_pending(env);
        auto result = ujr::JniLocalRef<jlongArray>::wrap(env, static_cast<jlongArray>(env->CallStaticObjectMethod(type.get(), method,
            static_cast<DomCallback*>(data)->callback.get(), reinterpret_cast<jlong>(context), reinterpret_cast<jlong>(value)))); ujr::JniException::throw_if_pending(env);
        jlong values[2]{}; env->GetLongArrayRegion(result.get(), 0, 2, values); ujr::JniException::throw_if_pending(env);
        if (exception) *exception = reinterpret_cast<ULJSValue>(values[1]);
        else if (values[1]) ulDestroyJSValue(reinterpret_cast<ULJSValue>(values[1]));
        return values[0] != 0;
    });
}
inline void dom_js_async(void* data, ULJSContext context, ULJSValue receiver, const ULJSValue* args, size_t count, ULJSPromiseResolver resolver) {
    ujr::jni_callback_guard([&](auto env) {
        ULJSPromiseResolver unwrapped = resolver;
        auto owner = ujr::JniLocalRef<jobject>::wrap(env, nullptr);
        try {
            auto resolver_type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/platform/jni/dom/JNIDomJSPromiseResolver")); ujr::JniException::throw_if_pending(env);
            auto wrap = env->GetStaticMethodID(resolver_type.get(), "wrap", "(J)Lnet/gamatron/ujr/platform/jni/dom/JNIDomJSPromiseResolver;"); ujr::JniException::throw_if_pending(env);
            owner = ujr::JniLocalRef<jobject>::wrap(env, env->CallStaticObjectMethod(resolver_type.get(), wrap, reinterpret_cast<jlong>(resolver))); ujr::JniException::throw_if_pending(env);
            unwrapped = nullptr; // the Java wrapper now owns and cleans this resolver
            if (count > static_cast<size_t>(INT32_MAX)) throw std::length_error("Too many async arguments");
            std::vector<jlong> handles; handles.reserve(count);
            for (size_t i = 0; i < count; ++i) handles.push_back(reinterpret_cast<jlong>(args[i]));
            auto arguments = ujr::JniLocalRef<jlongArray>::wrap(env, env->NewLongArray(static_cast<jsize>(count))); ujr::JniException::throw_if_pending(env);
            if (count) { env->SetLongArrayRegion(arguments.get(), 0, static_cast<jsize>(count), handles.data()); } ujr::JniException::throw_if_pending(env);
            auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/platform/jni/dom/JNIDomJSCallbacks")); ujr::JniException::throw_if_pending(env);
            auto method = env->GetStaticMethodID(type.get(), "async", "(Ljava/lang/Object;JJ[JLnet/gamatron/ujr/api/dom/DomJSPromiseResolver;)V"); ujr::JniException::throw_if_pending(env);
            env->CallStaticVoidMethod(type.get(), method, static_cast<DomCallback*>(data)->callback.get(), reinterpret_cast<jlong>(context), reinterpret_cast<jlong>(receiver), arguments.get(), owner.get()); ujr::JniException::throw_if_pending(env);
        } catch (...) {
            if (unwrapped) ulDestroyJSPromiseResolver(unwrapped);
            else if (owner.is_valid()) {
                try {
                    auto type = ujr::JniLocalRef<jclass>::wrap(env, env->GetObjectClass(owner.get())); ujr::JniException::throw_if_pending(env);
                    auto close = env->GetMethodID(type.get(), "close", "()V"); ujr::JniException::throw_if_pending(env);
                    env->CallVoidMethod(owner.get(), close); ujr::JniException::throw_if_pending(env);
                } catch (...) { /* Preserve the original callback failure. Cleaner remains a fallback. */ }
            }
            throw;
        }
    });
}
inline void dom_js_settled(void* data, ULJSContext context, ULJSValue result, bool rejected) {
    ujr::jni_callback_guard([&](auto env) {
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/platform/jni/dom/JNIDomJSCallbacks")); ujr::JniException::throw_if_pending(env);
        auto method = env->GetStaticMethodID(type.get(), "settled", "(Ljava/lang/Object;JJZ)V"); ujr::JniException::throw_if_pending(env);
        env->CallStaticVoidMethod(type.get(), method, static_cast<DomCallback*>(data)->callback.get(), reinterpret_cast<jlong>(context), reinterpret_cast<jlong>(result), static_cast<jboolean>(rejected)); ujr::JniException::throw_if_pending(env);
    });
}
inline size_t dom_js_event_args(void* data, ULJSContext context, ULJSValue* args, size_t capacity) {
    return ujr::jni_callback_guard([&](auto env) -> size_t {
        if (capacity > 16) throw std::length_error("Unexpected SDK event capacity");
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/platform/jni/dom/JNIDomJSCallbacks")); ujr::JniException::throw_if_pending(env);
        auto method = env->GetStaticMethodID(type.get(), "eventArgs", "(Ljava/lang/Object;JI)[J"); ujr::JniException::throw_if_pending(env);
        auto result = ujr::JniLocalRef<jlongArray>::wrap(env, static_cast<jlongArray>(env->CallStaticObjectMethod(type.get(), method,
            static_cast<DomCallback*>(data)->callback.get(), reinterpret_cast<jlong>(context), static_cast<jint>(capacity)))); ujr::JniException::throw_if_pending(env);
        auto count = env->GetArrayLength(result.get()); ujr::JniException::throw_if_pending(env);
        jlong handles[16]{};
        if (count) { env->GetLongArrayRegion(result.get(), 0, count, handles); } ujr::JniException::throw_if_pending(env);
        for (jsize i = 0; i < count; i++) args[i] = reinterpret_cast<ULJSValue>(handles[i]);
        return static_cast<size_t>(count);
    });
}
