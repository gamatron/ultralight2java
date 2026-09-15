#include "net_gamatron_ujr_platform_jni_wrapper_buffer_JNIUlBufferNative.h"
#include "net_gamatron_ujr_platform_jni_wrapper_buffer_JNIUlBufferNative_native_access.hpp"

#include <Ultralight/Buffer.h>

#include <memory>

#include "ujr/util/JniEntryGuard.hpp"
#include "ujr/wrapper/buffer/BufferNative.hpp"
#include "ujr/support/GC.hpp"

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_wrapper_buffer_JNIUlBufferNative_nativeAsByteBuffer(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBufferNative;

        auto *buffer = reinterpret_cast<ultralight::Buffer *>(JNIUlBufferNative::HANDLE.get(env, self));
        auto *data = buffer->data();
        auto size = buffer->size();

        return env->NewDirectByteBuffer(data, size);
    });
}

namespace ujr {
    JniLocalRef<jobject>
    BufferNative::as_java_buffer(const JniEnv &env, ultralight::RefPtr<ultralight::Buffer> buffer) {
        using native_access::JNIUlBufferNative;

        auto obj = JNIUlBufferNative::CLAZZ.alloc_object(env);
        auto *buffer_ref = buffer.LeakRef();
        try {
            JNIUlBufferNative::HANDLE.set(env, obj, reinterpret_cast<jlong>(buffer_ref));
            JNIUlBufferNative::IDENTITY.set(env, obj, reinterpret_cast<jlong>(buffer_ref));
            auto collector = std::make_unique<BufferCollector>(buffer_ref);
            JNIUlBufferNative::COLLECTOR.set(env, obj, reinterpret_cast<jlong>(collector.get()));
            GCSupport::attach_collector(env, obj, collector.get());
            collector.release();
            return obj;
        } catch (...) {
            buffer_ref->Release();
            throw;
        }
    }
} // namespace ujr
