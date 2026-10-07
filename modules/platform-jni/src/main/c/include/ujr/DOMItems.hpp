#pragma once
#include <Ultralight/CAPI/CAPI_DOMNode.h>
#include <Ultralight/String.h>
#include <vector>
#include "ujr/util/JniRef.hpp"
#include "ujr/util/JniException.hpp"

struct DomItems {
    std::vector<ultralight::String8> strings;
    std::vector<ULDOMNodeOrString> values;
    DomItems(ujr::JniEnv env, jobjectArray items) {
        auto array = env.wrap_argument(items).require_non_null_argument("items");
        auto count = env->GetArrayLength(array.get());
        strings.resize(static_cast<size_t>(count));
        values.resize(static_cast<size_t>(count));
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/api/dom/DomItem")); ujr::JniException::throw_if_pending(env);
        auto node_method = env->GetMethodID(type.get(), "node", "()Lnet/gamatron/ujr/api/dom/DomNode;"); ujr::JniException::throw_if_pending(env);
        auto text_method = env->GetMethodID(type.get(), "text", "()Ljava/lang/String;"); ujr::JniException::throw_if_pending(env);
        for (jsize i = 0; i < count; ++i) {
            auto item = ujr::JniLocalRef<jobject>::wrap(env, env->GetObjectArrayElement(array.get(), i)); ujr::JniException::throw_if_pending(env);
            item.require_non_null_argument("item");
            auto node = ujr::JniLocalRef<jobject>::wrap(env, env->CallObjectMethod(item.get(), node_method)); ujr::JniException::throw_if_pending(env);
            if (node.get()) {
                auto node_type = ujr::JniLocalRef<jclass>::wrap(env, env->GetObjectClass(node.get())); ujr::JniException::throw_if_pending(env);
                auto handle_method = env->GetMethodID(node_type.get(), "handleForView", "()J"); ujr::JniException::throw_if_pending(env);
                auto handle = env->CallLongMethod(node.get(), handle_method); ujr::JniException::throw_if_pending(env);
                values[static_cast<size_t>(i)] = {reinterpret_cast<ULDOMNode>(handle), nullptr, 0};
            } else {
                auto text = ujr::JniLocalRef<jstring>::wrap(env, static_cast<jstring>(env->CallObjectMethod(item.get(), text_method))); ujr::JniException::throw_if_pending(env);
                strings[static_cast<size_t>(i)] = ultralight::String(text.require_non_null_argument("text").to_utf16()).utf8();
                auto& utf8 = strings[static_cast<size_t>(i)];
                values[static_cast<size_t>(i)] = {nullptr, utf8.data(), utf8.length()};
            }
        }
    }
};
