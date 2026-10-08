#pragma once
#include <Ultralight/Renderer.h>
#if UL_HAS(GC_LISTENER)
#include <Ultralight/GCListener.h>
#include <memory>
#include "ujr/util/JniCallbackGuard.hpp"
#include "ujr/util/JniRef.hpp"
namespace ujr {
class GCListener final : public ultralight::GCListener, public std::enable_shared_from_this<GCListener> {
    JniGlobalRef<jobject> listener;
    jmethodID method(JniEnv env, const char* name, const char* signature) {
        auto type = JniLocalRef<jclass>::wrap(env, env->GetObjectClass(listener.get())); JniException::throw_if_pending(env);
        auto result = env->GetMethodID(type.get(), name, signature); JniException::throw_if_pending(env); return result;
    }
public:
    explicit GCListener(JniGlobalRef<jobject> listener) : listener(std::move(listener)) {}
    void OnRequestGC(ultralight::Renderer* caller, const ultralight::GCInfo& info, ultralight::CodeDropMode mode) override {
        auto alive = shared_from_this(); auto renderer = ultralight::RefPtr(caller);
        bool collect = jni_callback_guard([&](auto env) {
            auto result = env->CallBooleanMethod(listener.get(), method(env, "onRequestGC", "(DDJI)Z"),
                info.pressure, info.time_since_last_collect_ms, static_cast<jlong>(info.heap_bytes), static_cast<jint>(mode));
            JniException::throw_if_pending(env); return result == JNI_TRUE;
        });
        if (collect) jni_callback_guard([&](auto) { caller->CollectNow(mode); });
    }
    void OnPressureChanged(const ultralight::GCInfo& info) override {
        auto alive = shared_from_this();
        jni_callback_guard([&](auto env) {
            env->CallVoidMethod(listener.get(), method(env, "onPressureChanged", "(DDJ)V"),
                info.pressure, info.time_since_last_collect_ms, static_cast<jlong>(info.heap_bytes)); JniException::throw_if_pending(env);
        });
    }
    void OnCollectComplete(const ultralight::GCInfo& info, ultralight::CodeDropMode mode, double duration, uint64_t reclaimed) override {
        auto alive = shared_from_this();
        jni_callback_guard([&](auto env) {
            env->CallVoidMethod(listener.get(), method(env, "onCollectComplete", "(DDJIDJ)V"),
                info.pressure, info.time_since_last_collect_ms, static_cast<jlong>(info.heap_bytes), static_cast<jint>(mode), duration, static_cast<jlong>(reclaimed)); JniException::throw_if_pending(env);
        });
    }
};
}
#endif
