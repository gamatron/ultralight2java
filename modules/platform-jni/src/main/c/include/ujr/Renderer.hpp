#pragma once

#include <Ultralight/Renderer.h>
#include <memory>
#if UL_HAS(GC_LISTENER)
namespace ujr { class GCListener; }
#endif

#include "ujr/support/GC.hpp"

namespace ujr {
    class Renderer {
    public:
        explicit Renderer() = delete;

        static JniLocalRef<jobject> wrap(const JniEnv &env, ultralight::RefPtr<ultralight::Renderer> renderer);
    };

    class RendererCollector : public NativeCollector {
    public:
#if UL_HAS(GC_LISTENER)
        std::shared_ptr<GCListener> gc_listener;
#endif
    private:
        ultralight::Renderer *renderer;

    public:
        explicit RendererCollector(ultralight::Renderer *renderer);

        void collect() final;
    };
} // namespace ujr
