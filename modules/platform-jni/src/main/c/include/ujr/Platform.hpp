#pragma once

#include <Ultralight/platform/Clipboard.h>
#include <Ultralight/platform/FileSystem.h>
#include <Ultralight/platform/FontLoader.h>
#include <Ultralight/platform/Logger.h>
#include <Ultralight/platform/Platform.h>
#include <memory>
#include <set>
#include <string>
#include <Ultralight/platform/Thread.h>
#if UL_HAS(MEDIA)
#include <Ultralight/platform/AudioOutput.h>
#endif
#if UL_HAS(PROFILER)
#include <Ultralight/platform/Profiler.h>
#endif

#include "ujr/support/GC.hpp"

namespace ujr {
    class GPUDriver;
    class Platform {
    public:
        explicit Platform() = delete;

        static JniLocalRef<jobject> wrap(const JniEnv &env, ultralight::Platform &platform);
    };

    class PlatformCollector : public NativeCollector {
    public:
        std::shared_ptr<ultralight::FontLoader> font_loader;
        std::shared_ptr<ultralight::ThreadFactory> thread_factory;
#if UL_HAS(MEDIA)
        std::shared_ptr<ultralight::AudioOutput> audio_output;
#endif
#if UL_HAS(PROFILER)
        std::shared_ptr<ultralight::Profiler> profiler;
#endif
        std::set<std::string> image_source_ids;
        GPUDriver *gpu_driver;
        bool renderer_created;
        ultralight::Logger *logger;
        ultralight::FileSystem *filesystem;
        ultralight::Clipboard *clipboard;
        ultralight::SurfaceFactory *surface_factory;

        explicit PlatformCollector();

        void collect() final;
    };
} // namespace ujr
