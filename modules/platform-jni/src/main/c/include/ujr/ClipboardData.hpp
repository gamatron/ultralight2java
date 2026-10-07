#pragma once
#include <Ultralight/ClipboardData.h>
#include <limits>
#include <stdexcept>
#include <vector>
#include "ujr/util/JniRef.hpp"
#include "ujr/util/JniException.hpp"

namespace ujr {
inline ultralight::RefPtr<ultralight::ClipboardData> clipboard_from_java(JniEnv env, jobject payload) {
    auto result = ultralight::ClipboardData::Create();
    if (!payload) return result;
    auto type = JniLocalRef<jclass>::wrap(env, env->GetObjectClass(payload));
    JniException::throw_if_pending(env);
    auto types_method = env->GetMethodID(type.get(), "types", "()[Ljava/lang/String;"); JniException::throw_if_pending(env);
    auto values_method = env->GetMethodID(type.get(), "values", "()[Ljava/lang/Object;"); JniException::throw_if_pending(env);
    auto source_method = env->GetMethodID(type.get(), "sourceUrl", "()Ljava/lang/String;"); JniException::throw_if_pending(env);
    auto types = JniLocalRef<jobjectArray>::wrap(env, static_cast<jobjectArray>(env->CallObjectMethod(payload, types_method))); JniException::throw_if_pending(env);
    auto values = JniLocalRef<jobjectArray>::wrap(env, static_cast<jobjectArray>(env->CallObjectMethod(payload, values_method))); JniException::throw_if_pending(env);
    auto source = JniLocalRef<jstring>::wrap(env, static_cast<jstring>(env->CallObjectMethod(payload, source_method))); JniException::throw_if_pending(env);
    result->set_source_url(source.to_utf16());
    auto string_class = JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/String")); JniException::throw_if_pending(env);
    auto bytes_class = JniLocalRef<jclass>::wrap(env, env->FindClass("[B")); JniException::throw_if_pending(env);
    auto count = env->GetArrayLength(types.get());
    for (jsize i = 0; i < count; ++i) {
        auto key = JniLocalRef<jstring>::wrap(env, static_cast<jstring>(env->GetObjectArrayElement(types.get(), i))); JniException::throw_if_pending(env);
        auto value = JniLocalRef<jobject>::wrap(env, env->GetObjectArrayElement(values.get(), i)); JniException::throw_if_pending(env);
        ultralight::ClipboardValue native;
        if (value.get() && env->IsInstanceOf(value.get(), string_class.get())) {
            auto text = env.wrap_argument(static_cast<jstring>(value.get()));
            native = ultralight::String(text.to_utf16());
        } else if (value.get() && env->IsInstanceOf(value.get(), bytes_class.get())) {
            auto array = static_cast<jbyteArray>(value.get());
            std::vector<jbyte> bytes(static_cast<size_t>(env->GetArrayLength(array)));
            env->GetByteArrayRegion(array, 0, static_cast<jsize>(bytes.size()), bytes.data()); JniException::throw_if_pending(env);
            native = ultralight::Buffer::CreateFromCopy(bytes.data(), bytes.size());
        }
        result->Set(key.to_utf16(), native);
    }
    return result;
}

inline JniLocalRef<jobject> clipboard_to_java(const JniEnv& env, ultralight::RefPtr<ultralight::ClipboardData> payload) {
    if (!payload) payload = ultralight::ClipboardData::Create();
    if (payload->size() > static_cast<size_t>(INT32_MAX)) throw std::length_error("Clipboard payload too large");
    auto string_class = JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/String")); JniException::throw_if_pending(env);
    auto object_class = JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/Object")); JniException::throw_if_pending(env);
    auto count = static_cast<jsize>(payload->size());
    auto types = JniLocalRef<jobjectArray>::wrap(env, env->NewObjectArray(count, string_class.get(), nullptr)); JniException::throw_if_pending(env);
    auto values = JniLocalRef<jobjectArray>::wrap(env, env->NewObjectArray(count, object_class.get(), nullptr)); JniException::throw_if_pending(env);
    for (jsize i = 0; i < count; ++i) {
        auto key = payload->type_at(static_cast<size_t>(i));
        auto java_key = JniLocalRef<jstring>::from_utf16(env, key.utf16());
        env->SetObjectArrayElement(types.get(), i, java_key.get()); JniException::throw_if_pending(env);
        auto value = payload->Get(key);
        if (value.is_text()) {
            auto text = JniLocalRef<jstring>::from_utf16(env, value.text().utf16());
            env->SetObjectArrayElement(values.get(), i, text.get()); JniException::throw_if_pending(env);
        } else if (value.is_bytes()) {
            auto bytes = value.bytes();
            if (bytes->size() > static_cast<size_t>(INT32_MAX)) throw std::length_error("Clipboard value too large");
            auto array = JniLocalRef<jbyteArray>::wrap(env, env->NewByteArray(static_cast<jsize>(bytes->size()))); JniException::throw_if_pending(env);
            env->SetByteArrayRegion(array.get(), 0, static_cast<jsize>(bytes->size()), static_cast<const jbyte*>(bytes->data())); JniException::throw_if_pending(env);
            env->SetObjectArrayElement(values.get(), i, array.get()); JniException::throw_if_pending(env);
        }
    }
    auto type = JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/api/clipboard/ClipboardData")); JniException::throw_if_pending(env);
    auto ctor = env->GetMethodID(type.get(), "<init>", "([Ljava/lang/String;[Ljava/lang/Object;Ljava/lang/String;)V"); JniException::throw_if_pending(env);
    auto source = JniLocalRef<jstring>::from_utf16(env, payload->source_url().utf16());
    auto result = JniLocalRef<jobject>::wrap(env, env->NewObject(type.get(), ctor, types.get(), values.get(), source.get())); JniException::throw_if_pending(env);
    return result;
}
}
