#pragma once
#include <Ultralight/CAPI/CAPI_JSRuntime.h>
#include <JavaScriptCore/JavaScript.h>
#include "ujr/DOMCallbacks.hpp"

inline void dom_js_context_task(void* data, ULJSContext context) {
    ujr::jni_callback_guard([&](auto env) {
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/platform/jni/dom/JNIDomJSCallbacks")); ujr::JniException::throw_if_pending(env);
        auto method = env->GetStaticMethodID(type.get(), "contextTask", "(Ljava/lang/Object;J)V"); ujr::JniException::throw_if_pending(env);
        env->CallStaticVoidMethod(type.get(), method, static_cast<DomCallback*>(data)->callback.get(), reinterpret_cast<jlong>(context)); ujr::JniException::throw_if_pending(env);
    });
}

struct DomJSWorker {
    ujr::JniGlobalRef<jobject> callback;
    jmethodID run;
    jmethodID finish;
    DomJSWorker(ujr::JniEnv env, jobject work, jobject complete) : callback(ujr::JniGlobalRef<jobject>::null()) {
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/platform/jni/dom/JNIDomJSWorker")); ujr::JniException::throw_if_pending(env);
        auto ctor = env->GetMethodID(type.get(), "<init>", "(Ljava/lang/Runnable;Ljava/lang/Runnable;)V"); ujr::JniException::throw_if_pending(env);
        auto object = ujr::JniLocalRef<jobject>::wrap(env, env->NewObject(type.get(), ctor, work, complete)); ujr::JniException::throw_if_pending(env);
        callback = object.clone_as_global();
        run = env->GetMethodID(type.get(), "run", "()V"); ujr::JniException::throw_if_pending(env);
        finish = env->GetMethodID(type.get(), "finish", "()V"); ujr::JniException::throw_if_pending(env);
    }
};
inline void dom_js_worker_run(void* data) {
    ujr::jni_callback_guard([&](auto env) {
        auto task = static_cast<DomJSWorker*>(data);
        env->CallVoidMethod(task->callback.get(), task->run); ujr::JniException::throw_if_pending(env);
    });
}
inline void dom_js_worker_finish(void* data) {
    ujr::jni_callback_guard([&](auto env) {
        auto task = static_cast<DomJSWorker*>(data);
        env->CallVoidMethod(task->callback.get(), task->finish); ujr::JniException::throw_if_pending(env);
    });
}
inline void dom_js_worker_destroy(void* data) { delete static_cast<DomJSWorker*>(data); }
