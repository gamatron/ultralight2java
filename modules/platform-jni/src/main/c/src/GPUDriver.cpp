#include "ujr/GPUDriver.hpp"
#include <vector>
#include <cstddef>
#include <Ultralight/RenderTarget.h>
#include "ujr/util/JniException.hpp"

// SDK 2.0 packed layout, shared with GPUCommandLayout.java.
static_assert(sizeof(ultralight::Command) == 833);
static_assert(sizeof(ultralight::GPUState) == 820);
static_assert(offsetof(ultralight::GPUState, uniform_integer) == 98);
static_assert(offsetof(ultralight::GPUState, clip) == 291);
static_assert(offsetof(ultralight::GPUState, scissor_rect) == 804);
static_assert(sizeof(ultralight::RenderTarget) == 42);
static_assert(sizeof(ultralight::Vertex_2f_4ub_2f) == 20);
static_assert(sizeof(ultralight::Vertex_2f_4ub_2f_2f_28f) == 140);

namespace ujr {
GPUDriver::GPUDriver(JniGlobalRef<jobject> object) : target(std::move(object)), failure(JniGlobalRef<jthrowable>::null()) {
    auto env = JniEnv::require_existing_from_thread();
    auto cls = env->GetObjectClass(target.get());
    auto method = [&](const char *name, const char *sig) {
        auto id = env->GetMethodID(cls, name, sig);
        JniException::throw_if_pending(env);
        return id;
    };
    begin = method("beginSynchronize", "()V"); end = method("endSynchronize", "()V");
    create_texture = method("createTexture", "(IIIIILjava/nio/ByteBuffer;I)V");
    update_texture = method("updateTexture", "(IIIIILjava/nio/ByteBuffer;IIII)V");
    destroy_texture = method("destroyTexture", "(I)V");
    create_buffer = method("createRenderBuffer", "(IIII)V");
    destroy_buffer = method("destroyRenderBuffer", "(I)V");
    create_geometry = method("createGeometry", "(IILjava/nio/ByteBuffer;Ljava/nio/ByteBuffer;)V");
    update_geometry = method("updateGeometry", "(IILjava/nio/ByteBuffer;Ljava/nio/ByteBuffer;)V");
    destroy_geometry = method("destroyGeometry", "(I)V");
    commands = method("updateCommandList", "(Ljava/nio/ByteBuffer;)V");
    env->DeleteLocalRef(cls);
}
void GPUDriver::check(JNIEnv *env) {
    if (env->ExceptionCheck()) {
        auto exception = env->ExceptionOccurred();
        env->ExceptionClear();
        if (!failure.get()) failure = JniGlobalRef<jthrowable>::wrap(static_cast<jthrowable>(env->NewGlobalRef(exception)));
        env->DeleteLocalRef(exception);
    }
}
void GPUDriver::rethrowFailure(JNIEnv *env) { if (failure.get()) env->Throw(failure.get()); }
void GPUDriver::BeginSynchronize() {
    if (failure.get()) return;
    auto env = JniEnv::require_existing_from_thread(); env->CallVoidMethod(target.get(), begin); check(env.operator->());
}
void GPUDriver::EndSynchronize() {
    // Always let the implementation restore its GL state, including after a failed callback.
    auto env = JniEnv::require_existing_from_thread(); env->CallVoidMethod(target.get(), end); check(env.operator->());
}
void GPUDriver::texture(jmethodID method, uint32_t id, ultralight::RefPtr<ultralight::Bitmap> bitmap, uint32_t flags, const ultralight::IntRect* dirty) {
    if (failure.get()) return;
    auto env = JniEnv::require_existing_from_thread();
    bool locked = !bitmap->IsEmpty();
    void *pixels = locked ? bitmap->LockPixels() : nullptr;
    jobject data = pixels ? env->NewDirectByteBuffer(pixels, bitmap->size()) : nullptr;
    if (!env->ExceptionCheck() && dirty) env->CallVoidMethod(target.get(), method, static_cast<jint>(id),
        static_cast<jint>(bitmap->width()), static_cast<jint>(bitmap->height()),
        static_cast<jint>(bitmap->row_bytes()), static_cast<jint>(bitmap->format()), data,
        static_cast<jint>(dirty->left), static_cast<jint>(dirty->top), static_cast<jint>(dirty->right), static_cast<jint>(dirty->bottom));
    else if (!env->ExceptionCheck()) env->CallVoidMethod(target.get(), method, static_cast<jint>(id),
        static_cast<jint>(bitmap->width()), static_cast<jint>(bitmap->height()),
        static_cast<jint>(bitmap->row_bytes()), static_cast<jint>(bitmap->format()), data, static_cast<jint>(flags));
    check(env.operator->());
    if (data) env->DeleteLocalRef(data);
    if (locked) bitmap->UnlockPixels();
}
void GPUDriver::geometry(jmethodID method, uint32_t id, const ultralight::VertexBuffer &v, const ultralight::IndexBuffer &i) {
    if (failure.get()) return;
    auto env = JniEnv::require_existing_from_thread();
    auto vertices = env->NewDirectByteBuffer(v.data, v.size);
    if (env->ExceptionCheck()) { check(env.operator->()); return; }
    auto indices = env->NewDirectByteBuffer(i.data, i.size);
    if (!env->ExceptionCheck()) env->CallVoidMethod(target.get(), method, static_cast<jint>(id), static_cast<jint>(v.format), vertices, indices);
    check(env.operator->());
    env->DeleteLocalRef(vertices); env->DeleteLocalRef(indices);
}
void GPUDriver::CreateRenderBuffer(uint32_t id, const ultralight::RenderBuffer &b) {
    if (failure.get()) return;
    auto env = JniEnv::require_existing_from_thread();
    env->CallVoidMethod(target.get(), create_buffer, static_cast<jint>(id), static_cast<jint>(b.texture_id),
                       static_cast<jint>(b.width), static_cast<jint>(b.height)); check(env.operator->());
}
void GPUDriver::DestroyTexture(uint32_t id) {
    if (failure.get()) return;
    auto env = JniEnv::require_existing_from_thread(); env->CallVoidMethod(target.get(), destroy_texture, static_cast<jint>(id)); check(env.operator->());
}
void GPUDriver::DestroyRenderBuffer(uint32_t id) {
    if (failure.get()) return;
    auto env = JniEnv::require_existing_from_thread(); env->CallVoidMethod(target.get(), destroy_buffer, static_cast<jint>(id)); check(env.operator->());
}
void GPUDriver::DestroyGeometry(uint32_t id) {
    if (failure.get()) return;
    auto env = JniEnv::require_existing_from_thread(); env->CallVoidMethod(target.get(), destroy_geometry, static_cast<jint>(id)); check(env.operator->());
}
void GPUDriver::UpdateCommandList(const ultralight::CommandList &list) {
    if (failure.get() || !list.size) return;
    std::vector<ultralight::Command> copy(list.commands, list.commands + list.size);
    for (auto &command : copy) {
        if (command.command_type != ultralight::CommandType::DrawGeometry) continue;
        auto &s = command.gpu_state;
        ultralight::Matrix model; model.Set(s.transform);
        ultralight::Matrix projection;
        projection.SetOrthographicProjection(s.viewport_width, s.viewport_height, true);
        projection.Transform(model);
        s.transform = projection.GetMatrix4x4();
    }
    auto env = JniEnv::require_existing_from_thread();
    auto data = env->NewDirectByteBuffer(copy.data(), static_cast<jlong>(copy.size() * sizeof(ultralight::Command)));
    if (!env->ExceptionCheck()) env->CallVoidMethod(target.get(), commands, data);
    check(env.operator->()); env->DeleteLocalRef(data);
}
}
