#include "net_gamatron_ujr_platform_jni_wrapper_thread_JNIUlThreadRequest.h"
#include "ujr/wrapper/thread/NativeThread.hpp"
#include <Ultralight/String.h>
#include "ujr/util/JniEntryGuard.hpp"
JNIEXPORT jlongArray JNICALL Java_net_gamatron_ujr_platform_jni_wrapper_thread_JNIUlThreadRequest_nativeStart(JNIEnv* raw, jclass, jlong handle, jstring name) {
    return ujr::jni_entry_guard(raw, [&](auto env) {
        if (!handle) throw std::invalid_argument("Expired thread request");
        auto text = name ? ultralight::String(env.wrap_argument(name).to_utf16()).utf8() : ultralight::String8();
        auto* request = reinterpret_cast<ujr::NativeThreadRequest*>(handle);
        request->start(std::string(text.data() ? text.data() : "", text.length()));
        auto array = ujr::JniLocalRef<jlongArray>::wrap(env, env->NewLongArray(2)); ujr::JniException::throw_if_pending(env);
        jlong values[]{static_cast<jlong>(request->result.id), static_cast<jlong>(request->result.handle)};
        env->SetLongArrayRegion(array.get(), 0, 2, values); ujr::JniException::throw_if_pending(env); return array.leak();
    }, false);
}
