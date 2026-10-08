#pragma once
#include <Ultralight/platform/AudioOutput.h>
#if UL_HAS(MEDIA)
#include <mutex>
#include <unordered_map>
#include <stdexcept>
#include "ujr/util/JniCallbackGuard.hpp"
#include "ujr/util/JniRef.hpp"
namespace ujr {
class AudioOutput final : public ultralight::AudioOutput {
    JniGlobalRef<jobject> output;
    jmethodID create, push, volume, paused, flush, stop, destroy, position, preferred;
    std::mutex mutex;
    std::unordered_map<uint32_t, uint32_t> channels;
    jmethodID method(JniEnv env, jclass type, const char* name, const char* signature) {
        auto result = env->GetMethodID(type, name, signature); JniException::throw_if_pending(env); return result;
    }
    void control(jmethodID target, uint32_t id) {
        jni_callback_guard([&](auto env) { env->CallVoidMethod(output.get(), target, static_cast<jlong>(id)); JniException::throw_if_pending(env); });
    }
public:
    AudioOutput(JniEnv env, JniGlobalRef<jobject> output) : output(std::move(output)) {
        auto type = JniLocalRef<jclass>::wrap(env, env->GetObjectClass(this->output.get())); JniException::throw_if_pending(env);
        create = method(env, type.get(), "createStream", "(JJJ)V");
        push = method(env, type.get(), "pushSamples", "(J[FJ)V");
        volume = method(env, type.get(), "setVolume", "(JF)V");
        paused = method(env, type.get(), "setPaused", "(JZ)V");
        flush = method(env, type.get(), "flush", "(J)V"); stop = method(env, type.get(), "stop", "(J)V");
        destroy = method(env, type.get(), "destroyStream", "(J)V"); position = method(env, type.get(), "getPlaybackPosition", "(J)J");
        preferred = method(env, type.get(), "preferredOutputFormat", "()[J");
    }
    void CreateStream(uint32_t id, const ultralight::AudioStreamFormat& format) override {
        jni_callback_guard([&](auto env) {
            if (!format.channels || !format.sample_rate) throw std::invalid_argument("Invalid SDK audio stream format");
            { std::lock_guard lock(mutex); channels[id] = format.channels; }
            env->CallVoidMethod(output.get(), create, static_cast<jlong>(id), static_cast<jlong>(format.channels), static_cast<jlong>(format.sample_rate)); JniException::throw_if_pending(env);
        });
    }
    void PushSamples(uint32_t id, const float* samples, uint32_t frames) override {
        jni_callback_guard([&](auto env) {
            uint32_t channel_count;
            { std::lock_guard lock(mutex); auto found = channels.find(id); if (found == channels.end()) throw std::invalid_argument("Unknown audio stream"); channel_count = found->second; }
            uint64_t count = static_cast<uint64_t>(frames) * channel_count;
            if (count > INT32_MAX) throw std::length_error("Audio sample chunk exceeds Java array capacity");
            if (count && !samples) throw std::invalid_argument("Null audio samples");
            auto copied = JniLocalRef<jfloatArray>::wrap(env, env->NewFloatArray(static_cast<jsize>(count))); JniException::throw_if_pending(env);
            if (count) env->SetFloatArrayRegion(copied.get(), 0, static_cast<jsize>(count), samples); JniException::throw_if_pending(env);
            // No metadata lock spans Java callbacks: Flush/Stop must be able to unblock a waiting push.
            env->CallVoidMethod(output.get(), push, static_cast<jlong>(id), copied.get(), static_cast<jlong>(frames)); JniException::throw_if_pending(env);
        });
    }
    void SetVolume(uint32_t id, float value) override { jni_callback_guard([&](auto env) { env->CallVoidMethod(output.get(), volume, static_cast<jlong>(id), static_cast<jfloat>(value)); JniException::throw_if_pending(env); }); }
    void SetPaused(uint32_t id, bool value) override { jni_callback_guard([&](auto env) { env->CallVoidMethod(output.get(), paused, static_cast<jlong>(id), static_cast<jboolean>(value)); JniException::throw_if_pending(env); }); }
    void Flush(uint32_t id) override { control(flush, id); }
    void Stop(uint32_t id) override { control(stop, id); }
    void DestroyStream(uint32_t id) override {
        jni_callback_guard([&](auto env) {
            { std::lock_guard lock(mutex); channels.erase(id); }
            env->CallVoidMethod(output.get(), destroy, static_cast<jlong>(id)); JniException::throw_if_pending(env);
        });
    }
    uint64_t GetPlaybackPosition(uint32_t id) override {
        return jni_callback_guard([&](auto env) { auto result = env->CallLongMethod(output.get(), position, static_cast<jlong>(id)); JniException::throw_if_pending(env); return static_cast<uint64_t>(result); });
    }
    ultralight::AudioFormat preferred_output_format() const override {
        auto result = jni_callback_guard([&](auto env) -> ultralight::AudioFormat {
            auto array = JniLocalRef<jlongArray>::wrap(env, static_cast<jlongArray>(env->CallObjectMethod(output.get(), preferred))); JniException::throw_if_pending(env);
            if (!array.is_valid() || env->GetArrayLength(array.get()) != 2) throw std::invalid_argument("Invalid preferred audio format");
            jlong values[2]; env->GetLongArrayRegion(array.get(), 0, 2, values); JniException::throw_if_pending(env);
            for (auto value : values) if (value <= 0 || static_cast<uint64_t>(value) > UINT32_MAX) throw std::invalid_argument("Invalid preferred audio format");
            return {static_cast<uint32_t>(values[0]), static_cast<uint32_t>(values[1])};
        });
        return result.channels && result.sample_rate ? result : ultralight::AudioFormat{2, 48000};
    }
};
}
#endif
