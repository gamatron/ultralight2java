#pragma once
#include <Ultralight/CAPI/CAPI_DOMRange.h>
#include <Ultralight/CAPI/CAPI_DOMData.h>
#include <Ultralight/String.h>
#include <vector>
#include <cstring>
#include <stdexcept>
#include "ujr/util/JniRef.hpp"
#include "ujr/util/JniException.hpp"

template<typename... Args> inline jobject dom_value(ujr::JniEnv env, const char* name, const char* signature, Args... args) {
    auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass(name)); ujr::JniException::throw_if_pending(env);
    auto ctor = env->GetMethodID(type.get(), "<init>", signature); ujr::JniException::throw_if_pending(env);
    auto value = env->NewObject(type.get(), ctor, args...); ujr::JniException::throw_if_pending(env);
    return value;
}
inline jobject dom_color_to_java(ujr::JniEnv env, const ULColor& color) {
    return dom_value(env, "net/gamatron/ujr/api/dom/DomColor", "(FFFFII)V", color.r, color.g, color.b, color.a,
                     static_cast<jint>(color.space), static_cast<jint>(color.flags));
}
inline ULColor dom_color_from_java(ujr::JniEnv env, jobject color) {
    auto value = env.wrap_argument(color).require_non_null_argument("color");
    auto type = ujr::JniLocalRef<jclass>::wrap(env, env->GetObjectClass(value.get())); ujr::JniException::throw_if_pending(env);
    auto component = [&](const char* name) {
        auto field = env->GetFieldID(type.get(), name, "F"); ujr::JniException::throw_if_pending(env);
        return env->GetFloatField(value.get(), field);
    };
    auto code = [&](const char* name) {
        auto field = env->GetFieldID(type.get(), name, "I"); ujr::JniException::throw_if_pending(env);
        return static_cast<unsigned char>(env->GetIntField(value.get(), field));
    };
    return {component("r"), component("g"), component("b"), component("a"), code("space"), code("flags")};
}
inline jobject dom_rect_to_java(ujr::JniEnv env, const ULDOMRect& rect) {
    return dom_value(env, "net/gamatron/ujr/api/dom/DomRect", "(DDDD)V", rect.x, rect.y, rect.width, rect.height);
}
inline jobject dom_leaf_to_java(ujr::JniEnv env, const ULDOMDataLeafValue& value) {
    auto copied = ujr::JniLocalRef<jobject>::wrap(env, nullptr);
    switch (value.kind) {
        case kULDOMDataValueKind_Bool:
            copied = ujr::JniLocalRef<jobject>::wrap(env, dom_value(env, "java/lang/Boolean", "(Z)V", static_cast<jboolean>(value.bool_value))); break;
        case kULDOMDataValueKind_Int64:
            copied = ujr::JniLocalRef<jobject>::wrap(env, dom_value(env, "java/lang/Long", "(J)V", static_cast<jlong>(value.int64_value))); break;
        case kULDOMDataValueKind_Double:
            copied = ujr::JniLocalRef<jobject>::wrap(env, dom_value(env, "java/lang/Double", "(D)V", static_cast<jdouble>(value.double_value))); break;
        case kULDOMDataValueKind_String:
            copied = ujr::JniLocalRef<jobject>::wrap(env, ujr::JniLocalRef<jstring>::from_utf16(env,
                ultralight::String(value.string_value ? value.string_value : "", value.string_value ? value.string_length : 0).utf16()).leak()); break;
        case kULDOMDataValueKind_Color:
            copied = ujr::JniLocalRef<jobject>::wrap(env, dom_color_to_java(env, value.color_value)); break;
        default: break;
    }
    return dom_value(env, "net/gamatron/ujr/api/dom/DomDataValue", "(ILjava/lang/Object;)V", static_cast<jint>(value.kind), copied.get());
}
struct DomStringArray {
    std::vector<ultralight::String8> strings;
    std::vector<const char*> values;
    DomStringArray(ujr::JniEnv env, jobjectArray array) {
        env.wrap_argument(array).require_non_null_argument("strings");
        auto count = env->GetArrayLength(array);
        strings.reserve(static_cast<size_t>(count)); values.reserve(static_cast<size_t>(count));
        for (jsize i = 0; i < count; ++i) {
            auto item = ujr::JniLocalRef<jstring>::wrap(env, static_cast<jstring>(env->GetObjectArrayElement(array, i))); ujr::JniException::throw_if_pending(env);
            strings.push_back(ultralight::String(item.require_non_null_argument("string").to_utf16()).utf8());
            auto& text = strings.back();
            if (text.length() && std::memchr(text.data(), 0, text.length())) throw std::invalid_argument("Embedded NUL in string array");
            values.push_back(text.data());
        }
    }
};

struct DomPayloadArray {
    std::vector<ultralight::String8> names, strings;
    std::vector<ULDOMDataPayloadEntry> values;
    DomPayloadArray(ujr::JniEnv env, jobjectArray array) {
        jsize count = array ? env->GetArrayLength(array) : 0;
        names.reserve(count); strings.reserve(count); values.reserve(count);
        for (jsize i = 0; i < count; ++i) {
            auto entry = ujr::JniLocalRef<jobject>::wrap(env, env->GetObjectArrayElement(array, i)); ujr::JniException::throw_if_pending(env);
            entry.require_non_null_argument("payload entry");
            auto type = ujr::JniLocalRef<jclass>::wrap(env, env->GetObjectClass(entry.get())); ujr::JniException::throw_if_pending(env);
            auto name_field = env->GetFieldID(type.get(), "name", "Ljava/lang/String;"); ujr::JniException::throw_if_pending(env);
            auto value_field = env->GetFieldID(type.get(), "value", "Lnet/gamatron/ujr/api/dom/DomDataValue;"); ujr::JniException::throw_if_pending(env);
            auto name = ujr::JniLocalRef<jstring>::wrap(env, static_cast<jstring>(env->GetObjectField(entry.get(), name_field))); ujr::JniException::throw_if_pending(env);
            auto leaf = ujr::JniLocalRef<jobject>::wrap(env, env->GetObjectField(entry.get(), value_field)); ujr::JniException::throw_if_pending(env);
            leaf.require_non_null_argument("payload value");
            names.push_back(ultralight::String(name.require_non_null_argument("payload name").to_utf16()).utf8());
            auto& copied_name = names.back();
            if (copied_name.length() && std::memchr(copied_name.data(), 0, copied_name.length())) throw std::invalid_argument("Embedded NUL in payload name");
            auto leaf_type = ujr::JniLocalRef<jclass>::wrap(env, env->GetObjectClass(leaf.get())); ujr::JniException::throw_if_pending(env);
            auto kind_field = env->GetFieldID(leaf_type.get(), "kind", "I"); ujr::JniException::throw_if_pending(env);
            auto object_field = env->GetFieldID(leaf_type.get(), "value", "Ljava/lang/Object;"); ujr::JniException::throw_if_pending(env);
            auto kind = env->GetIntField(leaf.get(), kind_field);
            if (kind < 0 || kind > 255) throw std::invalid_argument("Invalid payload kind");
            auto object = ujr::JniLocalRef<jobject>::wrap(env, env->GetObjectField(leaf.get(), object_field)); ujr::JniException::throw_if_pending(env);
            ULDOMDataPayloadEntry value{}; value.name = copied_name.data(); value.value.kind = static_cast<unsigned char>(kind);
            auto require_type = [&](const char* class_name) {
                auto expected = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass(class_name)); ujr::JniException::throw_if_pending(env);
                if (!object.get() || !env->IsInstanceOf(object.get(), expected.get())) throw std::invalid_argument("Payload value does not match its kind");
                return expected;
            };
            switch (kind) {
                case kULDOMDataValueKind_Bool: {
                    auto expected = require_type("java/lang/Boolean");
                    auto method = env->GetMethodID(expected.get(), "booleanValue", "()Z"); ujr::JniException::throw_if_pending(env);
                    value.value.bool_value = env->CallBooleanMethod(object.get(), method); break;
                }
                case kULDOMDataValueKind_Int64: {
                    auto expected = require_type("java/lang/Long");
                    auto method = env->GetMethodID(expected.get(), "longValue", "()J"); ujr::JniException::throw_if_pending(env);
                    value.value.int64_value = env->CallLongMethod(object.get(), method); break;
                }
                case kULDOMDataValueKind_Double: {
                    auto expected = require_type("java/lang/Double");
                    auto method = env->GetMethodID(expected.get(), "doubleValue", "()D"); ujr::JniException::throw_if_pending(env);
                    value.value.double_value = env->CallDoubleMethod(object.get(), method); break;
                }
                case kULDOMDataValueKind_String: {
                    if (object.get()) { auto expected = require_type("java/lang/String"); }
                    strings.push_back(object.get() ? ultralight::String(env.wrap_argument(static_cast<jstring>(object.get())).to_utf16()).utf8() : ultralight::String8());
                    value.value.string_value = strings.back().data(); value.value.string_length = strings.back().length(); break;
                }
                case kULDOMDataValueKind_Color: {
                    auto expected = require_type("net/gamatron/ujr/api/dom/DomColor");
                    value.value.color_value = dom_color_from_java(env, object.get()); break;
                }
                default: break; // SDK validates permitted payload kinds.
            }
            ujr::JniException::throw_if_pending(env);
            values.push_back(value);
        }
    }
};
