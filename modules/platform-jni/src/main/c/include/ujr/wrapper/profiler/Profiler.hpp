#pragma once
#include <Ultralight/platform/Profiler.h>
#if UL_HAS(PROFILER)
#include <Ultralight/String.h>
#include "ujr/util/JniCallbackGuard.hpp"
#include "ujr/util/JniRef.hpp"
namespace ujr {
class Profiler final : public ultralight::Profiler {
    JniGlobalRef<jobject> profiler;
    jmethodID begin_scope, end_scope, begin_frame, end_frame, emit_event, emit_counter, begin_event, end_event;
    jmethodID method(JniEnv env, jclass type, const char* name, const char* signature) {
        auto result = env->GetMethodID(type, name, signature); JniException::throw_if_pending(env); return result;
    }
    static JniLocalRef<jstring> text(JniEnv env, const char* value) {
        return value ? JniLocalRef<jstring>::from_utf16(env, ultralight::String(value).utf16()) : JniLocalRef<jstring>::null(env);
    }
public:
    Profiler(JniEnv env, JniGlobalRef<jobject> profiler) : profiler(std::move(profiler)) {
        auto type = JniLocalRef<jclass>::wrap(env, env->GetObjectClass(this->profiler.get())); JniException::throw_if_pending(env);
        begin_scope = method(env, type.get(), "beginScope", "(Ljava/lang/String;)V");
        end_scope = method(env, type.get(), "endScope", "()V");
        begin_frame = method(env, type.get(), "beginFrame", "(J)V");
        end_frame = method(env, type.get(), "endFrame", "()V");
        emit_event = method(env, type.get(), "emitEvent", "(Ljava/lang/String;Ljava/lang/String;)V");
        emit_counter = method(env, type.get(), "emitCounter", "(Ljava/lang/String;J)V");
        begin_event = method(env, type.get(), "beginEvent", "(Ljava/lang/String;Ljava/lang/String;)J");
        end_event = method(env, type.get(), "endEvent", "(J)V");
    }
    void BeginScope(const char* name) override {
        jni_callback_guard([&](auto env) { auto copied = text(env, name); env->CallVoidMethod(profiler.get(), begin_scope, copied.get()); JniException::throw_if_pending(env); });
    }
    void EndScope() override { jni_callback_guard([&](auto env) { env->CallVoidMethod(profiler.get(), end_scope); JniException::throw_if_pending(env); }); }
    void BeginFrame(uint64_t id) override { jni_callback_guard([&](auto env) { env->CallVoidMethod(profiler.get(), begin_frame, static_cast<jlong>(id)); JniException::throw_if_pending(env); }); }
    void EndFrame() override { jni_callback_guard([&](auto env) { env->CallVoidMethod(profiler.get(), end_frame); JniException::throw_if_pending(env); }); }
    void EmitEvent(const char* name, const char* detail) override {
        jni_callback_guard([&](auto env) { auto copied = text(env, name); auto extra = text(env, detail); env->CallVoidMethod(profiler.get(), emit_event, copied.get(), extra.get()); JniException::throw_if_pending(env); });
    }
    void EmitCounter(const char* name, int64_t value) override {
        jni_callback_guard([&](auto env) { auto copied = text(env, name); env->CallVoidMethod(profiler.get(), emit_counter, copied.get(), static_cast<jlong>(value)); JniException::throw_if_pending(env); });
    }
    uint64_t BeginEvent(const char* name, const char* detail) override {
        return jni_callback_guard([&](auto env) { auto copied = text(env, name); auto extra = text(env, detail); auto result = env->CallLongMethod(profiler.get(), begin_event, copied.get(), extra.get()); JniException::throw_if_pending(env); return static_cast<uint64_t>(result); });
    }
    void EndEvent(uint64_t id) override { jni_callback_guard([&](auto env) { env->CallVoidMethod(profiler.get(), end_event, static_cast<jlong>(id)); JniException::throw_if_pending(env); }); }
};
}
#endif
