#pragma once
#include <Ultralight/CAPI/CAPI_JSBuffer.h>
#include <limits>
#include <vector>
#include "ujr/DOMValues.hpp"

inline jbyteArray dom_js_copy_bytes(ujr::JniEnv env, const void* data, size_t size) {
    if (!data) return nullptr;
    if (size > static_cast<size_t>(std::numeric_limits<jsize>::max())) throw std::invalid_argument("Buffer exceeds Java array capacity");
    auto result = ujr::JniLocalRef<jbyteArray>::wrap(env, env->NewByteArray(static_cast<jsize>(size))); ujr::JniException::throw_if_pending(env);
    if (size) env->SetByteArrayRegion(result.get(), 0, static_cast<jsize>(size), static_cast<const jbyte*>(data));
    ujr::JniException::throw_if_pending(env);
    return result.leak();
}

struct DomJSByteInput {
    std::vector<jbyte> bytes;
    DomJSByteInput(ujr::JniEnv env, jbyteArray input) {
        env.wrap_argument(input).require_non_null_argument("bytes");
        bytes.resize(env->GetArrayLength(input)); ujr::JniException::throw_if_pending(env);
        if (!bytes.empty()) env->GetByteArrayRegion(input, 0, static_cast<jsize>(bytes.size()), bytes.data());
        ujr::JniException::throw_if_pending(env);
    }
};

struct DomJSBuffer {
    ULBuffer value = nullptr;
    explicit DomJSBuffer(ULBuffer value) : value(value) {}
    ~DomJSBuffer() { if (value) ulDestroyBuffer(value); }
    DomJSBuffer(const DomJSBuffer&) = delete;
};

inline void dom_js_release_shared_bytes(void* user_data, void*) {
    delete static_cast<ujr::JniGlobalRef<jobject>*>(user_data);
}

// Slice the remaining range before acquiring its address. The slice retains the
// original direct allocation, and the SDK retains this global reference until release.
inline ULBuffer dom_js_shared_buffer(ujr::JniEnv env, jobject buffer) {
    auto input = env.wrap_argument(buffer).require_non_null_argument("buffer");
    auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/nio/ByteBuffer")); ujr::JniException::throw_if_pending(env);
    auto read_only = env->GetMethodID(type.get(), "isReadOnly", "()Z"); ujr::JniException::throw_if_pending(env);
    bool readonly = env->CallBooleanMethod(input.get(), read_only); ujr::JniException::throw_if_pending(env);
    if (readonly) throw std::invalid_argument("Shared buffer must be writable");
    auto slice_method = env->GetMethodID(type.get(), "slice", "()Ljava/nio/ByteBuffer;"); ujr::JniException::throw_if_pending(env);
    auto slice = ujr::JniLocalRef<jobject>::wrap(env, env->CallObjectMethod(input.get(), slice_method)); ujr::JniException::throw_if_pending(env);
    auto size = env->GetDirectBufferCapacity(slice.get()); ujr::JniException::throw_if_pending(env);
    auto data = env->GetDirectBufferAddress(slice.get()); ujr::JniException::throw_if_pending(env);
    if (size < 0 || (size > 0 && !data)) throw std::invalid_argument("Shared buffer must be direct");
    auto retained = std::make_unique<ujr::JniGlobalRef<jobject>>(slice.clone_as_global());
    auto result = ulCreateBuffer(data, static_cast<size_t>(size), retained.get(), dom_js_release_shared_bytes);
    if (result) retained.release();
    return result;
}

inline void dom_js_require_array_type(jint type) {
    if (type < kULJSTypedArrayType_None || type > kULJSTypedArrayType_BigUint64) throw std::invalid_argument("Invalid typed array type");
}
