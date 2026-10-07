#pragma once
#include <Ultralight/platform/GPUDriver.h>
#include "ujr/util/JniRef.hpp"

namespace ujr {
class GPUDriver final : public ultralight::GPUDriver {
    JniGlobalRef<jobject> target;
    JniGlobalRef<jthrowable> failure;
    jmethodID begin, end, create_texture, update_texture, destroy_texture;
    jmethodID create_buffer, destroy_buffer, create_geometry, update_geometry, destroy_geometry, commands;
    uint32_t next_texture = 1, next_buffer = 1, next_geometry = 1;
    void check(JNIEnv *env);
    void texture(jmethodID method, uint32_t id, ultralight::RefPtr<ultralight::Bitmap> bitmap, uint32_t flags, const ultralight::IntRect* dirty);
    void geometry(jmethodID method, uint32_t id, const ultralight::VertexBuffer &v, const ultralight::IndexBuffer &i);
public:
    explicit GPUDriver(JniGlobalRef<jobject> target);
    void rethrowFailure(JNIEnv *env);
    void BeginSynchronize() override;
    void EndSynchronize() override;
    uint32_t NextTextureId() override { return next_texture++; }
    uint32_t NextRenderBufferId() override { return next_buffer++; }
    uint32_t NextGeometryId() override { return next_geometry++; }
    void CreateTexture(uint32_t id, ultralight::RefPtr<ultralight::Bitmap> bitmap, uint32_t flags) override { texture(create_texture, id, bitmap, flags, nullptr); }
    void UpdateTexture(uint32_t id, ultralight::RefPtr<ultralight::Bitmap> bitmap, const ultralight::IntRect& dirty) override { texture(update_texture, id, bitmap, 0, &dirty); }
    void DestroyTexture(uint32_t id) override;
    void CreateRenderBuffer(uint32_t id, const ultralight::RenderBuffer &buffer) override;
    void DestroyRenderBuffer(uint32_t id) override;
    void CreateGeometry(uint32_t id, const ultralight::VertexBuffer &v, const ultralight::IndexBuffer &i) override { geometry(create_geometry, id, v, i); }
    void UpdateGeometry(uint32_t id, const ultralight::VertexBuffer &v, const ultralight::IndexBuffer &i) override { geometry(update_geometry, id, v, i); }
    void DestroyGeometry(uint32_t id) override;
    void UpdateCommandList(const ultralight::CommandList &list) override;
};
}
