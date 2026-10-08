#pragma once
#include <Ultralight/CAPI/CAPI_JSClass.h>
#include "ujr/DOMJavaScriptAPI.hpp"
#include <mutex>
#include <unordered_set>

// Only dereference Java holders allocated here, never a foreign SDK holder.
struct DomJSHolder : DomCallback {
    inline static std::mutex mutex;
    inline static std::unordered_set<void*> holders;
    explicit DomJSHolder(ujr::JniGlobalRef<jobject> value) : DomCallback(std::move(value)) {
        std::lock_guard<std::mutex> lock(mutex); holders.insert(this);
    }
    ~DomJSHolder() { std::lock_guard<std::mutex> lock(mutex); holders.erase(this); }
    static DomJSHolder* checked(void* value) {
        if (!value) return nullptr;
        std::lock_guard<std::mutex> lock(mutex);
        if (!holders.count(value)) throw std::invalid_argument("Instance holder was not created by the Java binding");
        return static_cast<DomJSHolder*>(value);
    }
};
inline void dom_js_holder_destroy(void* data) {
    std::unique_ptr<DomJSHolder> holder(static_cast<DomJSHolder*>(data));
    if (!holder) return;
    ujr::jni_callback_guard([&](auto env) {
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/AutoCloseable")); ujr::JniException::throw_if_pending(env);
        auto method = env->GetMethodID(type.get(), "close", "()V"); ujr::JniException::throw_if_pending(env);
        env->CallVoidMethod(holder->callback.get(), method); ujr::JniException::throw_if_pending(env);
    });
}
inline ujr::JniLocalRef<jlongArray> dom_js_class_arguments(ujr::JniEnv env, const ULJSValue* args, size_t count) {
    if (count > static_cast<size_t>(INT32_MAX)) throw std::length_error("Too many class callback arguments");
    std::vector<jlong> handles; handles.reserve(count);
    for (size_t i = 0; i < count; i++) handles.push_back(reinterpret_cast<jlong>(args[i]));
    auto result = ujr::JniLocalRef<jlongArray>::wrap(env, env->NewLongArray(static_cast<jsize>(count))); ujr::JniException::throw_if_pending(env);
    if (count) { env->SetLongArrayRegion(result.get(), 0, static_cast<jsize>(count), handles.data()); } ujr::JniException::throw_if_pending(env);
    return result;
}
inline ujr::JniLocalRef<jclass> dom_js_class_callbacks(ujr::JniEnv env) {
    auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/platform/jni/dom/JNIDomJSCallbacks"));
    ujr::JniException::throw_if_pending(env); return type;
}
inline void* dom_js_class_construct(void* data, ULJSContext context, const ULJSValue* args, size_t count,
                                    void** out_holder, ULUserDataDestroyCallback* destroy_holder, ULJSValue* exception) {
    return ujr::jni_callback_guard([&](auto env) -> void* {
        auto arguments = dom_js_class_arguments(env, args, count); auto type = dom_js_class_callbacks(env);
        auto method = env->GetStaticMethodID(type.get(), "construct", "(Ljava/lang/Object;J[J)Lnet/gamatron/ujr/platform/jni/dom/JNIDomJSConstructionResult;"); ujr::JniException::throw_if_pending(env);
        auto result = ujr::JniLocalRef<jobject>::wrap(env, env->CallStaticObjectMethod(type.get(), method, static_cast<DomCallback*>(data)->callback.get(), reinterpret_cast<jlong>(context), arguments.get())); ujr::JniException::throw_if_pending(env);
        auto result_type = ujr::JniLocalRef<jclass>::wrap(env, env->GetObjectClass(result.get())); ujr::JniException::throw_if_pending(env);
        auto instance_method = env->GetMethodID(result_type.get(), "instance", "()J"); ujr::JniException::throw_if_pending(env);
        auto holder_method = env->GetMethodID(result_type.get(), "holder", "()Ljava/lang/AutoCloseable;"); ujr::JniException::throw_if_pending(env);
        auto error_method = env->GetMethodID(result_type.get(), "exception", "()J"); ujr::JniException::throw_if_pending(env);
        auto instance = env->CallLongMethod(result.get(), instance_method); ujr::JniException::throw_if_pending(env);
        auto holder = ujr::JniLocalRef<jobject>::wrap(env, env->CallObjectMethod(result.get(), holder_method)); ujr::JniException::throw_if_pending(env);
        auto error = reinterpret_cast<ULJSValue>(env->CallLongMethod(result.get(), error_method)); ujr::JniException::throw_if_pending(env);
        if (exception) *exception = error; else if (error) ulDestroyJSValue(error);
        if (holder) {
            auto ownership = std::make_unique<DomJSHolder>(holder.clone_as_global());
            *out_holder = ownership.release(); *destroy_holder = dom_js_holder_destroy;
        }
        return reinterpret_cast<void*>(instance);
    });
}
inline void dom_js_class_destruct(void* data, void* instance) {
    ujr::jni_callback_guard([&](auto env) {
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/util/function/LongConsumer")); ujr::JniException::throw_if_pending(env);
        auto method = env->GetMethodID(type.get(), "accept", "(J)V"); ujr::JniException::throw_if_pending(env);
        env->CallVoidMethod(static_cast<DomCallback*>(data)->callback.get(), method, reinterpret_cast<jlong>(instance)); ujr::JniException::throw_if_pending(env);
    });
}
inline ULJSValue dom_js_class_method(void* data, ULJSContext context, void* instance, ULJSValue receiver,
                                    const ULJSValue* args, size_t count, ULJSValue* exception) {
    return ujr::jni_callback_guard([&](auto env) -> ULJSValue {
        auto arguments = dom_js_class_arguments(env, args, count); auto type = dom_js_class_callbacks(env);
        auto method = env->GetStaticMethodID(type.get(), "classMethod", "(Ljava/lang/Object;JJJ[J)[J"); ujr::JniException::throw_if_pending(env);
        auto result = ujr::JniLocalRef<jlongArray>::wrap(env, static_cast<jlongArray>(env->CallStaticObjectMethod(type.get(), method, static_cast<DomCallback*>(data)->callback.get(), reinterpret_cast<jlong>(instance), reinterpret_cast<jlong>(context), reinterpret_cast<jlong>(receiver), arguments.get()))); ujr::JniException::throw_if_pending(env);
        jlong values[2]{}; env->GetLongArrayRegion(result.get(), 0, 2, values); ujr::JniException::throw_if_pending(env);
        if (exception) *exception = reinterpret_cast<ULJSValue>(values[1]); else if (values[1]) ulDestroyJSValue(reinterpret_cast<ULJSValue>(values[1]));
        return reinterpret_cast<ULJSValue>(values[0]);
    });
}
inline ULJSValue dom_js_class_get(void* data, ULJSContext context, void* instance, ULJSValue* exception) {
    return ujr::jni_callback_guard([&](auto env) -> ULJSValue {
        auto type = dom_js_class_callbacks(env);
        auto method = env->GetStaticMethodID(type.get(), "classGet", "(Ljava/lang/Object;JJ)[J"); ujr::JniException::throw_if_pending(env);
        auto result = ujr::JniLocalRef<jlongArray>::wrap(env, static_cast<jlongArray>(env->CallStaticObjectMethod(type.get(), method, static_cast<DomCallback*>(data)->callback.get(), reinterpret_cast<jlong>(instance), reinterpret_cast<jlong>(context)))); ujr::JniException::throw_if_pending(env);
        jlong values[2]{}; env->GetLongArrayRegion(result.get(), 0, 2, values); ujr::JniException::throw_if_pending(env);
        if (exception) *exception = reinterpret_cast<ULJSValue>(values[1]); else if (values[1]) ulDestroyJSValue(reinterpret_cast<ULJSValue>(values[1]));
        return reinterpret_cast<ULJSValue>(values[0]);
    });
}
inline bool dom_js_class_set(void* data, ULJSContext context, void* instance, ULJSValue value, ULJSValue* exception) {
    return ujr::jni_callback_guard([&](auto env) {
        auto type = dom_js_class_callbacks(env);
        auto method = env->GetStaticMethodID(type.get(), "classSet", "(Ljava/lang/Object;JJJ)[J"); ujr::JniException::throw_if_pending(env);
        auto result = ujr::JniLocalRef<jlongArray>::wrap(env, static_cast<jlongArray>(env->CallStaticObjectMethod(type.get(), method, static_cast<DomCallback*>(data)->callback.get(), reinterpret_cast<jlong>(instance), reinterpret_cast<jlong>(context), reinterpret_cast<jlong>(value)))); ujr::JniException::throw_if_pending(env);
        jlong values[2]{}; env->GetLongArrayRegion(result.get(), 0, 2, values); ujr::JniException::throw_if_pending(env);
        if (exception) *exception = reinterpret_cast<ULJSValue>(values[1]); else if (values[1]) ulDestroyJSValue(reinterpret_cast<ULJSValue>(values[1]));
        return values[0] != 0;
    });
}
inline jobject dom_js_class_object(ujr::JniEnv env, ULJSValue value, bool taken) {
    auto type = ujr::JniLocalRef<jclass>::null(env);
    jmethodID method;
    try {
        type = dom_js_class_callbacks(env);
        method = env->GetStaticMethodID(type.get(), "wrapClassObject", "(JZ)Lnet/gamatron/ujr/api/dom/DomJSClassObject;");
        ujr::JniException::throw_if_pending(env);
    } catch (...) { ulDestroyJSValue(value); throw; }
    auto result = env->CallStaticObjectMethod(type.get(), method, reinterpret_cast<jlong>(value), static_cast<jboolean>(taken)); ujr::JniException::throw_if_pending(env);
    return result;
}
