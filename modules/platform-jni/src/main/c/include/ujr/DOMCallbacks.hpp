#pragma once
#include <Ultralight/CAPI/CAPI_DOMTriggers.h>
#include <Ultralight/CAPI/CAPI_DOMData.h>
#include <Ultralight/CAPI/CAPI_String.h>
#include "ujr/util/JniCallbackGuard.hpp"
#include "ujr/util/JniException.hpp"
#include "ujr/util/JniRef.hpp"
#include "ujr/DOMValues.hpp"

struct DomCallback {
    ujr::JniGlobalRef<jobject> callback;
    explicit DomCallback(ujr::JniGlobalRef<jobject> value) : callback(std::move(value)) {}
};

inline void dom_destroy_callback(void* data) { delete static_cast<DomCallback*>(data); }
inline bool dom_injection_filter(void* data, const ULDOMTriggersInjectionRequest* request) {
    return ujr::jni_callback_guard([&](auto env) {
        auto origin = ujr::JniLocalRef<jstring>::from_utf16(env, ultralight::String(request->origin ? request->origin : "").utf16());
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/platform/jni/dom/JNIDomCallbacks")); ujr::JniException::throw_if_pending(env);
        auto filter = env->GetStaticMethodID(type.get(), "filter", "(Ljava/lang/Object;JLjava/lang/String;ZZ)Z"); ujr::JniException::throw_if_pending(env);
        auto result = env->CallStaticBooleanMethod(type.get(), filter, static_cast<DomCallback*>(data)->callback.get(), reinterpret_cast<jlong>(request->triggers), origin.get(), static_cast<jboolean>(request->is_main_frame), static_cast<jboolean>(request->rules_allow)); ujr::JniException::throw_if_pending(env);
        return result == JNI_TRUE;
    });
}

inline void dom_dispatch(void* data, const char* method, jlong first, jlong second) {
    ujr::jni_callback_guard([&](auto env) {
        auto clazz = env->FindClass("net/gamatron/ujr/platform/jni/dom/JNIDomCallbacks");
        ujr::JniException::throw_if_pending(env);
        auto id = env->GetStaticMethodID(clazz, method, "(Ljava/lang/Object;JJ)V");
        ujr::JniException::throw_if_pending(env);
        env->CallStaticVoidMethod(clazz, id, static_cast<DomCallback*>(data)->callback.get(), first, second);
        env->DeleteLocalRef(clazz);
        ujr::JniException::throw_if_pending(env);
    });
}

inline void dom_event_callback(void* data, ULDOMEvent event) {
    dom_dispatch(data, "event", reinterpret_cast<jlong>(event), 0);
}
inline void dom_delegated_callback(void* data, ULDOMEvent event, ULDOMElement target) {
    dom_dispatch(data, "delegated", reinterpret_cast<jlong>(event), reinterpret_cast<jlong>(target));
}
inline void dom_ready_callback(void* data, ULDOMDocument document) {
    dom_dispatch(data, "ready", reinterpret_cast<jlong>(document), 0);
}

inline const void* dom_data_acquire(void* data) { return data; }
inline void dom_record_callback(ULDOMDataRecord record, const void* data) {
    dom_dispatch(const_cast<void*>(data), "record", reinterpret_cast<jlong>(record), 0);
}

inline void dom_change_callback(void* data, unsigned int slot, const ULDOMDataLeafValue* value) {
    ujr::jni_callback_guard([&](auto env) {
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/util/function/BiConsumer")); ujr::JniException::throw_if_pending(env);
        auto method = env->GetMethodID(type.get(), "accept", "(Ljava/lang/Object;Ljava/lang/Object;)V"); ujr::JniException::throw_if_pending(env);
        auto index = ujr::JniLocalRef<jobject>::wrap(env, dom_value(env, "java/lang/Integer", "(I)V", static_cast<jint>(slot)));
        auto copied = ujr::JniLocalRef<jobject>::wrap(env, value ? dom_leaf_to_java(env, *value) : nullptr);
        env->CallVoidMethod(static_cast<DomCallback*>(data)->callback.get(), method, index.get(), copied.get());
        ujr::JniException::throw_if_pending(env);
    });
}
inline void dom_format_callback(void* data, const ULDOMDataLeafValue* value, ULString output) {
    ujr::jni_callback_guard([&](auto env) {
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/util/function/Function")); ujr::JniException::throw_if_pending(env);
        auto method = env->GetMethodID(type.get(), "apply", "(Ljava/lang/Object;)Ljava/lang/Object;"); ujr::JniException::throw_if_pending(env);
        auto copied = ujr::JniLocalRef<jobject>::wrap(env, value ? dom_leaf_to_java(env, *value) : nullptr);
        auto text = ujr::JniLocalRef<jstring>::wrap(env, static_cast<jstring>(env->CallObjectMethod(static_cast<DomCallback*>(data)->callback.get(), method, copied.get())));
        ujr::JniException::throw_if_pending(env);
        auto utf8 = ultralight::String(text.require_non_null_argument("formatter result").to_utf16()).utf8();
        auto formatted = ulCreateStringUTF8(utf8.data(), utf8.length());
        if (!formatted) throw std::bad_alloc();
        ulStringAssignString(output, formatted);
        ulDestroyString(formatted);
    });
}
inline void dom_action_callback(void* data, unsigned int slot, const ULDOMDataActionSource* source,
                                const ULDOMDataPayloadEntry* payload, size_t count, ULDOMDataTable staging) {
    ujr::jni_callback_guard([&](auto env) {
        if (count > static_cast<size_t>(INT32_MAX)) throw std::length_error("Too many action payload fields");
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/api/dom/DomDataPayload")); ujr::JniException::throw_if_pending(env);
        auto entries = ujr::JniLocalRef<jobjectArray>::wrap(env, env->NewObjectArray(static_cast<jsize>(count), type.get(), nullptr)); ujr::JniException::throw_if_pending(env);
        for (size_t i = 0; i < count; ++i) {
            auto name = ujr::JniLocalRef<jstring>::from_utf16(env, ultralight::String(payload[i].name).utf16());
            auto value = ujr::JniLocalRef<jobject>::wrap(env, dom_leaf_to_java(env, payload[i].value));
            auto entry = ujr::JniLocalRef<jobject>::wrap(env, dom_value(env, "net/gamatron/ujr/api/dom/DomDataPayload", "(Ljava/lang/String;Lnet/gamatron/ujr/api/dom/DomDataValue;)V", name.get(), value.get()));
            env->SetObjectArrayElement(entries.get(), static_cast<jsize>(i), entry.get()); ujr::JniException::throw_if_pending(env);
        }
        auto origin = ujr::JniLocalRef<jobject>::wrap(env, nullptr);
        if (source) {
            auto key = ujr::JniLocalRef<jstring>::from_utf16(env, ultralight::String(source->string_key ? source->string_key : "", source->string_key ? source->string_key_length : 0).utf16());
            origin = ujr::JniLocalRef<jobject>::wrap(env, dom_value(env, "net/gamatron/ujr/api/dom/DomDataActionSource", "(IZJLjava/lang/String;)V", static_cast<jint>(source->list_slot), static_cast<jboolean>(source->is_string_key), static_cast<jlong>(source->int_key), key.get()));
        }
        auto callback = static_cast<DomCallback*>(data)->callback.get();
        auto callback_type = ujr::JniLocalRef<jclass>::wrap(env, env->GetObjectClass(callback)); ujr::JniException::throw_if_pending(env);
        auto dispatch = env->GetMethodID(callback_type.get(), "dispatch", "(ILnet/gamatron/ujr/api/dom/DomDataActionSource;[Lnet/gamatron/ujr/api/dom/DomDataPayload;J)V"); ujr::JniException::throw_if_pending(env);
        env->CallVoidMethod(callback, dispatch, static_cast<jint>(slot), origin.get(), entries.get(), reinterpret_cast<jlong>(staging)); ujr::JniException::throw_if_pending(env);
    });
}
