#pragma once
#include "ujr/wrapper/thread/NativeThread.hpp"
#include <Ultralight/String.h>
#include "ujr/util/JniCallbackGuard.hpp"
#include "ujr/util/JniRef.hpp"
namespace ujr {
class ThreadFactory final : public ultralight::ThreadFactory, public std::enable_shared_from_this<ThreadFactory> {
    JniGlobalRef<jobject> factory;
    jmethodID create;
public:
    ThreadFactory(JniEnv env, JniGlobalRef<jobject> factory) : factory(std::move(factory)) {
        auto type = JniLocalRef<jclass>::wrap(env, env->GetObjectClass(this->factory.get())); JniException::throw_if_pending(env);
        create = env->GetMethodID(type.get(), "createThread", "(JLjava/lang/String;I)V"); JniException::throw_if_pending(env);
    }
    bool CreateThread(const char* name, ultralight::ThreadType type, ultralight::ThreadEntryPoint entry, void* data, ultralight::CreateThreadResult& result) override {
        auto alive = shared_from_this(); NativeThreadRequest request{entry, data};
        jni_callback_guard([&](auto env) {
            auto copied = name ? JniLocalRef<jstring>::from_utf16(env, ultralight::String(name).utf16()) : JniLocalRef<jstring>::null(env);
            env->CallVoidMethod(factory.get(), create, reinterpret_cast<jlong>(&request), copied.get(), static_cast<jint>(type)); JniException::throw_if_pending(env);
        });
        // A Java error after start must not report failure: SDK would free data still used by the new thread.
        if (request.started) { result = request.result; return true; }
        return false;
    }
};
}
