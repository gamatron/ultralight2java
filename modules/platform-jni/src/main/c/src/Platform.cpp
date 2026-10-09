#include "net_gamatron_ujr_api_config_UlDiagnosticsLevel_native_access.hpp"
#include "net_gamatron_ujr_api_config_UlEffectQuality_native_access.hpp"
#include "net_gamatron_ujr_api_config_UlMemoryProfile_native_access.hpp"
#include "net_gamatron_ujr_api_logger_UltralightLogLevel_native_access.hpp"
#include "net_gamatron_ujr_api_config_UlConfig_native_access.hpp"
#include "net_gamatron_ujr_api_config_UlFaceWinding_native_access.hpp"
#include "net_gamatron_ujr_api_config_UlFontHinting_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlPlatform.h"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_wrapper_clipboard_JNIUlClipboardNative_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_wrapper_filesystem_JNIUlFilesystemNative_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_wrapper_logger_JNIUlLoggerNative_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_wrapper_surface_JNIUlSurfaceFactoryNative_native_access.hpp"

#include <AppCore/Platform.h>
#include <Ultralight/platform/Config.h>
#include <Ultralight/platform/Platform.h>
#include <Ultralight/Renderer.h>
#include <Ultralight/Ultralight.h>
#include <Ultralight/CAPI/CAPI_Color.h>
#include <Ultralight/CAPI/CAPI_String.h>
#include "ujr/DOMValues.hpp"

#include <memory>
#include <stdexcept>

#include "ujr/Platform.hpp"
#include "ujr/javascript/JSContext.hpp"
#include <Ultralight/ImageSource.h>
#include "ujr/wrapper/thread/ThreadFactory.hpp"
#include "ujr/wrapper/audio/AudioOutput.hpp"
#include "ujr/wrapper/profiler/Profiler.hpp"
#include "ujr/GPUDriver.hpp"
#include "ujr/Renderer.hpp"
#include "ujr/util/JniEntryGuard.hpp"
#include "ujr/wrapper/clipboard/Clipboard.hpp"
#include "ujr/wrapper/filesystem/Filesystem.hpp"
#include "ujr/wrapper/logger/Logger.hpp"
#include "ujr/wrapper/surface/SurfaceFactory.hpp"

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeSetGPUDriver(JNIEnv *env, jobject self, jobject driver) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlPlatform;
        auto *collector = reinterpret_cast<ujr::PlatformCollector *>(JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));
        if (collector->renderer_created) throw std::runtime_error("GPUDriver must be set before creating the renderer");
        auto j_driver = env.wrap_argument(driver);
        auto *replacement = j_driver.is_valid() ? new ujr::GPUDriver(j_driver.clone_as_global()) : nullptr;
        ultralight::Platform::instance().set_gpu_driver(replacement);
        delete collector->gpu_driver;
        collector->gpu_driver = replacement;
    });
}

JNIEXPORT jstring JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeVersion(JNIEnv *env, jobject) {
    return env->NewStringUTF(UltralightVersionString());
}
JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeParseColor(JNIEnv* raw, jobject, jstring css) {
    return ujr::jni_entry_guard(raw, [&](auto env) {
        auto text = css ? ultralight::String(env.wrap_argument(css).to_utf16()).utf8() : ultralight::String8();
        return dom_color_to_java(env, ulColorParse(css ? text.data() : nullptr));
    });
}
JNIEXPORT jstring JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeColorToHexString(JNIEnv* raw, jobject, jobject color) {
    return ujr::jni_entry_guard(raw, [&](auto env) {
        struct OwnedString { ULString value; ~OwnedString() { ulDestroyString(value); } } text{ulColorToHexString(dom_color_from_java(env, color))};
        ultralight::String copied(text.value ? ulStringGetData(text.value) : "", text.value ? ulStringGetLength(text.value) : 0);
        return ujr::JniLocalRef<jstring>::from_utf16(env, copied.utf16()).leak();
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeSetConfig(JNIEnv *env, jobject self, jobject config) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::UlConfig;
        using ujr::native_access::UlFaceWinding;
        using ujr::native_access::UlFontHinting;
        using ujr::native_access::JNIUlPlatform;

        // Check that the config object is not null
        env.wrap_argument(config).require_non_null_argument("config");

        // Begin the translation
        ultralight::Config native_config;

        native_config.cache_path
            = UlConfig::CACHE_PATH.get(env, config).require_non_null_argument("config.cachePath").to_utf16();
        native_config.resource_path_prefix = UlConfig::RESOURCE_PATH_PREFIX.get(env, config)
                                                 .require_non_null_argument("config.resourcePathPrefix")
                                                 .to_utf16();

        auto face_winding = UlConfig::FACE_WINDING.get(env, config).require_non_null_argument("config.faceWinding");
        if (face_winding == UlFaceWinding::CLOCKWISE.get(env)) {
            native_config.face_winding = ultralight::FaceWinding::Clockwise;
        } else if (face_winding == UlFaceWinding::COUNTER_CLOCKWISE.get(env)) {
            native_config.face_winding = ultralight::FaceWinding::CounterClockwise;
        } else {
            throw std::runtime_error("Unexpected face winding value");
        }

        auto font_hinting = UlConfig::FONT_HINTING.get(env, config).require_non_null_argument("config.fontHinting");
        if (font_hinting == UlFontHinting::SMOOTH.get(env)) {
            native_config.font_hinting = ultralight::FontHinting::Smooth;
        } else if (font_hinting == UlFontHinting::NORMAL.get(env)) {
            native_config.font_hinting = ultralight::FontHinting::Normal;
        } else if (font_hinting == UlFontHinting::MONOCHROME.get(env)) {
            native_config.font_hinting = ultralight::FontHinting::Monochrome;
        } else if (font_hinting == UlFontHinting::NONE.get(env)) {
            native_config.font_hinting = ultralight::FontHinting::None;
        } else {
            throw std::runtime_error("Unexpected font hinting value");
        }

        native_config.font_gamma = UlConfig::FONT_GAMMA.get(env, config);
        native_config.user_stylesheet
            = UlConfig::USER_STYLESHEET.get(env, config).require_non_null_argument("config.userStylesheet").to_utf16();
        native_config.force_repaint = UlConfig::FORCE_REPAINT.get(env, config);
        // SDK 2 schedules animations through renderer display refresh.
        // Scroll timing uses the display refresh rate in SDK 2.
        native_config.recycle_delay = UlConfig::RECYCLE_DELAY.get(env, config);
        native_config.memory_cache_size = static_cast<uint32_t>(UlConfig::MEMORY_CACHE_SIZE.get(env, config));
        native_config.page_cache_size = static_cast<uint32_t>(UlConfig::PAGE_CACHE_SIZE.get(env, config));
        native_config.override_ram_size = static_cast<uint32_t>(UlConfig::OVERRIDE_RAM_SIZE.get(env, config));
        native_config.min_large_heap_size = static_cast<uint32_t>(UlConfig::MIN_LARGE_HEAP_SIZE.get(env, config));
        native_config.min_small_heap_size = static_cast<uint32_t>(UlConfig::MIN_SMALL_HEAP_SIZE.get(env, config));
        native_config.num_renderer_threads = static_cast<uint32_t>(UlConfig::NUM_RENDERER_THREADS.get(env, config));
        native_config.max_update_time = UlConfig::MAX_UPDATE_TIME.get(env, config);
        native_config.bitmap_alignment = static_cast<uint32_t>(UlConfig::BITMAP_ALIGNMENT.get(env, config));

        native_config.font_contrast = UlConfig::FONT_CONTRAST.get(env, config);
        native_config.font_stem_darkening = UlConfig::FONT_STEM_DARKENING.get(env, config);
        native_config.font_embolden = UlConfig::FONT_EMBOLDEN.get(env, config);
        native_config.enable_photon = UlConfig::ENABLE_PHOTON.get(env, config);
        native_config.enable_photon_text = UlConfig::ENABLE_PHOTON_TEXT.get(env, config);
        auto photonTextMinPx = UlConfig::PHOTON_TEXT_MIN_PX.get(env, config);
        if (photonTextMinPx < 0 || photonTextMinPx > UINT32_MAX) throw std::invalid_argument("Invalid photonTextMinPx");
        native_config.photon_text_min_px = static_cast<uint32_t>(photonTextMinPx);
        native_config.page_settle_delay = UlConfig::PAGE_SETTLE_DELAY.get(env, config);
        native_config.page_settle_tick = UlConfig::PAGE_SETTLE_TICK.get(env, config);
        native_config.idle_gc_enabled = UlConfig::IDLE_GC_ENABLED.get(env, config);
        native_config.idle_gc_idle_time = UlConfig::IDLE_GC_IDLE_TIME.get(env, config);
        auto memoryProfile = UlConfig::MEMORY_PROFILE.get(env, config).require_non_null_argument("memoryProfile");
        if (memoryProfile == ujr::native_access::UlMemoryProfile::BALANCED.get(env)) native_config.memory_profile = ultralight::MemoryProfile::Balanced;
        else if (memoryProfile == ujr::native_access::UlMemoryProfile::LOW_MEMORY.get(env)) native_config.memory_profile = ultralight::MemoryProfile::LowMemory;
        else if (memoryProfile == ujr::native_access::UlMemoryProfile::PERFORMANCE.get(env)) native_config.memory_profile = ultralight::MemoryProfile::Performance;
        else throw std::invalid_argument("Invalid memoryProfile");
        auto effectQuality = UlConfig::EFFECT_QUALITY.get(env, config).require_non_null_argument("effectQuality");
        if (effectQuality == ujr::native_access::UlEffectQuality::LOW.get(env)) native_config.effect_quality = ultralight::EffectQuality::Low;
        else if (effectQuality == ujr::native_access::UlEffectQuality::MEDIUM.get(env)) native_config.effect_quality = ultralight::EffectQuality::Medium;
        else if (effectQuality == ujr::native_access::UlEffectQuality::HIGH.get(env)) native_config.effect_quality = ultralight::EffectQuality::High;
        else throw std::invalid_argument("Invalid effectQuality");
        auto maxHeapSize = UlConfig::MAX_HEAP_SIZE.get(env, config);
        if (maxHeapSize < 0 || maxHeapSize > UINT32_MAX) throw std::invalid_argument("Invalid maxHeapSize");
        native_config.max_heap_size = static_cast<uint32_t>(maxHeapSize);
        native_config.ignore_ssl_errors = UlConfig::IGNORE_SSL_ERRORS.get(env, config);
        native_config.use_system_certificate_store = UlConfig::USE_SYSTEM_CERTIFICATE_STORE.get(env, config);
        native_config.paint_full_layers = UlConfig::PAINT_FULL_LAYERS.get(env, config);
        auto resourceSampleInterval = UlConfig::RESOURCE_SAMPLE_INTERVAL.get(env, config);
        if (resourceSampleInterval < 0 || resourceSampleInterval > UINT32_MAX) throw std::invalid_argument("Invalid resourceSampleInterval");
        native_config.resource_sample_interval = static_cast<uint32_t>(resourceSampleInterval);
        native_config.diagnostics.developer_mode = UlConfig::DEVELOPER_MODE.get(env, config);
        auto javascriptDiagnostics = UlConfig::JAVASCRIPT_DIAGNOSTICS.get(env, config).require_non_null_argument("javascriptDiagnostics");
        if (javascriptDiagnostics == ujr::native_access::UlDiagnosticsLevel::OFF.get(env)) native_config.diagnostics.javascript = ultralight::DiagnosticsLevel::Off;
        else if (javascriptDiagnostics == ujr::native_access::UlDiagnosticsLevel::WARN.get(env)) native_config.diagnostics.javascript = ultralight::DiagnosticsLevel::Warn;
        else if (javascriptDiagnostics == ujr::native_access::UlDiagnosticsLevel::STRICT.get(env)) native_config.diagnostics.javascript = ultralight::DiagnosticsLevel::Strict;
        else if (javascriptDiagnostics == ujr::native_access::UlDiagnosticsLevel::AUTO.get(env)) native_config.diagnostics.javascript = ultralight::DiagnosticsLevel::Auto;
        else throw std::invalid_argument("Invalid javascriptDiagnostics");
        auto domDiagnostics = UlConfig::DOM_DIAGNOSTICS.get(env, config).require_non_null_argument("domDiagnostics");
        if (domDiagnostics == ujr::native_access::UlDiagnosticsLevel::OFF.get(env)) native_config.diagnostics.dom = ultralight::DiagnosticsLevel::Off;
        else if (domDiagnostics == ujr::native_access::UlDiagnosticsLevel::WARN.get(env)) native_config.diagnostics.dom = ultralight::DiagnosticsLevel::Warn;
        else if (domDiagnostics == ujr::native_access::UlDiagnosticsLevel::STRICT.get(env)) native_config.diagnostics.dom = ultralight::DiagnosticsLevel::Strict;
        else if (domDiagnostics == ujr::native_access::UlDiagnosticsLevel::AUTO.get(env)) native_config.diagnostics.dom = ultralight::DiagnosticsLevel::Auto;
        else throw std::invalid_argument("Invalid domDiagnostics");
        auto minimumLogLevel = UlConfig::MINIMUM_LOG_LEVEL.get(env, config).require_non_null_argument("minimumLogLevel");
        if (minimumLogLevel == ujr::native_access::UltralightLogLevel::FATAL.get(env)) native_config.diagnostics.min_log_level = ultralight::LogLevel::Fatal;
        else if (minimumLogLevel == ujr::native_access::UltralightLogLevel::ERROR.get(env)) native_config.diagnostics.min_log_level = ultralight::LogLevel::Error;
        else if (minimumLogLevel == ujr::native_access::UltralightLogLevel::WARNING.get(env)) native_config.diagnostics.min_log_level = ultralight::LogLevel::Warning;
        else if (minimumLogLevel == ujr::native_access::UltralightLogLevel::INFO.get(env)) native_config.diagnostics.min_log_level = ultralight::LogLevel::Info;
        else if (minimumLogLevel == ujr::native_access::UltralightLogLevel::DEBUG.get(env)) native_config.diagnostics.min_log_level = ultralight::LogLevel::Debug;
        else throw std::invalid_argument("Invalid minimumLogLevel");

        reinterpret_cast<ultralight::Platform *>(JNIUlPlatform::HANDLE.get(env, self))->set_config(native_config);
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeUsePlatformFontLoader(JNIEnv *env, jobject self) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlPlatform;

        auto *platform = reinterpret_cast<ultralight::Platform *>(JNIUlPlatform::HANDLE.get(env, self));
        auto* collector = reinterpret_cast<ujr::PlatformCollector*>(JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));
        if (collector->renderer_created) throw std::invalid_argument("Install the font loader before creating the renderer");
        platform->set_font_loader(ultralight::GetPlatformFontLoader()); collector->font_loader.reset();
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeSetLogger(JNIEnv *env, jobject self, jobject logger) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlPlatform;

        auto *collector = reinterpret_cast<ujr::PlatformCollector *>(JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));

        auto j_logger = env.wrap_argument(logger);
        auto *platform = reinterpret_cast<ultralight::Platform *>(JNIUlPlatform::HANDLE.get(env, self));

        ultralight::Logger *new_native_logger = nullptr;

        if (j_logger.is_valid()) {
            new_native_logger = new ujr::Logger(j_logger.clone_as_global());
        }

        auto *old_logger = collector->logger;
        platform->set_logger(new_native_logger);
        collector->logger = new_native_logger;
        delete old_logger;
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeGetLogger(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) -> jobject {
        using ujr::native_access::JNIUlPlatform;
        using ujr::native_access::JNIUlLoggerNative;

        auto *collector = reinterpret_cast<ujr::PlatformCollector *>(JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));
        if (!collector->logger) {
            // No logger set, return null
            return nullptr;
        }

        // Test if the logger is a JNI logger
        auto *jni_logger = dynamic_cast<ujr::Logger *>(collector->logger);
        if (jni_logger) {
            // It is, we can return the Java logger
            return jni_logger->get_j_logger().get();
        }

        // We have to construct a Java logger wrapper
        auto jni_logger_ref = JNIUlLoggerNative::CLAZZ.alloc_object(env);
        JNIUlLoggerNative::HANDLE.set(env, jni_logger_ref, reinterpret_cast<jlong>(collector->logger));

        return jni_logger_ref.leak();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeSetFilesystem(
    JNIEnv *env, jobject self, jobject filesystem
) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlPlatform;

        auto *collector = reinterpret_cast<ujr::PlatformCollector *>(JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));

        auto j_filesystem = env.wrap_argument(filesystem);
        auto *platform = reinterpret_cast<ultralight::Platform *>(JNIUlPlatform::HANDLE.get(env, self));

        ultralight::FileSystem *new_native_filesystem = nullptr;

        if (j_filesystem.is_valid()) {
            new_native_filesystem = new ujr::Filesystem(j_filesystem.clone_as_global());
        }

        auto *old_filesystem = collector->filesystem;
        platform->set_file_system(new_native_filesystem);
        collector->filesystem = new_native_filesystem;
        delete old_filesystem;
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeGetFilesystem(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) -> jobject {
        using ujr::native_access::JNIUlPlatform;
        using ujr::native_access::JNIUlFilesystemNative;

        auto *collector = reinterpret_cast<ujr::PlatformCollector *>(JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));
        if (!collector->filesystem) {
            // No filesystem set, return null
            return nullptr;
        }

        // Test if the filesystem is a JNI filesystem
        auto *jni_filesystem = dynamic_cast<ujr::Filesystem *>(collector->filesystem);
        if (jni_filesystem) {
            // It is, we can return the Java filesystem
            return jni_filesystem->get_j_filesystem().get();
        }

        // We have to construct a Java filesystem wrapper
        auto jni_filesystem_ref = JNIUlFilesystemNative::CLAZZ.alloc_object(env);
        JNIUlFilesystemNative::HANDLE.set(env, jni_filesystem_ref, reinterpret_cast<jlong>(collector->filesystem));

        return jni_filesystem_ref.leak();
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeSetClipboard(JNIEnv *env, jobject self, jobject clipboard) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlPlatform;

        auto *collector = reinterpret_cast<ujr::PlatformCollector *>(JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));

        auto j_clipboard = env.wrap_argument(clipboard);
        auto *platform = reinterpret_cast<ultralight::Platform *>(JNIUlPlatform::HANDLE.get(env, self));

        ultralight::Clipboard *new_native_clipboard = nullptr;

        if (j_clipboard.is_valid()) {
            new_native_clipboard = new ujr::Clipboard(j_clipboard.clone_as_global());
        }

        auto *old_clipboard = collector->clipboard;
        platform->set_clipboard(new_native_clipboard);
        collector->clipboard = new_native_clipboard;
        delete old_clipboard;
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeGetClipboard(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) -> jobject {
        using ujr::native_access::JNIUlPlatform;
        using ujr::native_access::JNIUlClipboardNative;

        auto *collector = reinterpret_cast<ujr::PlatformCollector *>(JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));

        if (!collector->clipboard) {
            // No clipboard set, return null
            return nullptr;
        }

        // Test if the clipboard is a JNI clipboard
        auto *jni_clipboard = dynamic_cast<ujr::Clipboard *>(collector->clipboard);
        if (jni_clipboard) {
            // It is, we can return the Java clipboard
            return jni_clipboard->get_j_clipboard().get();
        }

        // We have to construct a Java clipboard wrapper
        auto jni_clipboard_ref = JNIUlClipboardNative::CLAZZ.alloc_object(env);
        JNIUlClipboardNative::HANDLE.set(env, jni_clipboard_ref, reinterpret_cast<jlong>(collector->clipboard));

        return jni_clipboard_ref.leak();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeSetSurfaceFactory(
    JNIEnv *env, jobject self, jobject surface_factory
) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlPlatform;

        auto *collector = reinterpret_cast<ujr::PlatformCollector *>(JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));

        auto j_surface_factory = env.wrap_argument(surface_factory);
        auto *platform = reinterpret_cast<ultralight::Platform *>(JNIUlPlatform::HANDLE.get(env, self));

        ultralight::SurfaceFactory *new_native_surface_factory = nullptr;

        if (j_surface_factory.is_valid()) {
            new_native_surface_factory = new ujr::SurfaceFactory(j_surface_factory.clone_as_global());
        }

        auto *old_surface_factory = collector->surface_factory;
        platform->set_surface_factory(new_native_surface_factory);
        collector->surface_factory = new_native_surface_factory;
        delete old_surface_factory;
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeSurfaceFactory(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) -> jobject {
        using ujr::native_access::JNIUlPlatform;
        using ujr::native_access::JNIUlSurfaceFactoryNative;

        auto *collector = reinterpret_cast<ujr::PlatformCollector *>(JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));

        if (!collector->surface_factory) {
            // No surface factory set, return null
            return nullptr;
        }

        // Test if the surface factory is a JNI surface factory
        auto *jni_surface_factory = dynamic_cast<ujr::SurfaceFactory *>(collector->surface_factory);
        if (jni_surface_factory) {
            // It is, we can return the Java surface factory
            return jni_surface_factory->get_j_surface_factory().get();
        }

        // We have to construct a Java surface factory wrapper
        auto jni_surface_factory_ref = JNIUlSurfaceFactoryNative::CLAZZ.alloc_object(env);
        JNIUlSurfaceFactoryNative::HANDLE
            .set(env, jni_surface_factory_ref, reinterpret_cast<jlong>(collector->surface_factory));

        return jni_surface_factory_ref.leak();
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeCreateRenderer(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) -> jobject {
        using ujr::native_access::JNIUlPlatform;
        auto *collector = reinterpret_cast<ujr::PlatformCollector *>(JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));
        ujr::validate_renderer_javascript_order(env);
        collector->renderer_created = true;
        auto ul_renderer = ultralight::Renderer::Create();
        ujr::note_renderer_created();
        auto renderer = ujr::Renderer::wrap(env, ul_renderer);

        return renderer.leak();
    });
}

namespace ujr {
    PlatformCollector::PlatformCollector()
        : gpu_driver(nullptr)
        , renderer_created(false)
        , logger(nullptr)
        , filesystem(nullptr)
        , clipboard(nullptr)
        , surface_factory(nullptr) {}

    void PlatformCollector::collect() {
        auto &platform = ultralight::Platform::instance();
        for (const auto& id : image_source_ids) ultralight::ImageSourceProvider::instance().RemoveImageSource(ultralight::String(id.data(),id.size()));
        image_source_ids.clear();
        platform.set_font_loader(nullptr); font_loader.reset();
        platform.set_thread_factory(nullptr); thread_factory.reset();
#if UL_HAS(MEDIA)
        platform.set_audio_output(nullptr); audio_output.reset();
#endif
#if UL_HAS(PROFILER)
        platform.set_profiler(nullptr); profiler.reset();
#endif
        platform.set_gpu_driver(nullptr);
        platform.set_logger(nullptr);
        platform.set_file_system(nullptr);
        platform.set_clipboard(nullptr);
        platform.set_surface_factory(nullptr);
        delete gpu_driver;
        delete logger;
        delete filesystem;
        delete clipboard;
        delete surface_factory;
    }

    JniLocalRef<jobject> Platform::wrap(const JniEnv &env, ultralight::Platform &platform) {
        using ujr::native_access::JNIUlPlatform;

        auto collector = std::make_unique<ujr::PlatformCollector>();

        // Allocate the object and set the native handle and collector
        auto j_platform = JNIUlPlatform::CLAZZ.alloc_object(env);
        JNIUlPlatform::HANDLE.set(env, j_platform, reinterpret_cast<jlong>(&platform));
        JNIUlPlatform::IDENTITY.set(env, j_platform, reinterpret_cast<jlong>(&platform));
        JNIUlPlatform::NATIVE_COLLECTOR.set(env, j_platform, reinterpret_cast<jlong>(collector.get()));

        // Attach the collector to the platform
        ujr::GCSupport::attach_collector(env, j_platform, collector.get());

        collector.release();
        return j_platform;
    }
} // namespace ujr

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeSetProfiler(JNIEnv* raw, jobject self, jobject profiler) {
    ujr::jni_entry_guard(raw, [&](auto env) {
#if UL_HAS(PROFILER)
        auto* collector = reinterpret_cast<ujr::PlatformCollector*>(ujr::native_access::JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));
        if (collector->renderer_created) throw std::runtime_error("Profiler must be installed before creating the renderer");
        std::shared_ptr<ultralight::Profiler> next = profiler ? std::make_shared<ujr::Profiler>(env, env.wrap_argument(profiler).clone_as_global()) : nullptr;
        ultralight::Platform::instance().set_profiler(next.get()); collector->profiler = std::move(next);
#else
        if (profiler) {
            auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/UnsupportedOperationException")); ujr::JniException::throw_if_pending(env);
            env->ThrowNew(type.get(), "Profiler requires a Pro SDK with PROFILER enabled"); ujr::JniException::throw_if_pending(env);
        }
#endif
    });
}
JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeValidateServiceClose(JNIEnv* raw, jobject self) {
    ujr::jni_entry_guard(raw, [&](auto env) {
        auto* thread_collector = reinterpret_cast<ujr::PlatformCollector*>(ujr::native_access::JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));
        if (thread_collector->renderer_created && thread_collector->thread_factory) {
            auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/IllegalStateException")); ujr::JniException::throw_if_pending(env);
            env->ThrowNew(type.get(), "Close the environment to destroy the renderer before its thread factory"); ujr::JniException::throw_if_pending(env);
        }

#if UL_HAS(MEDIA)
        auto* media_collector = reinterpret_cast<ujr::PlatformCollector*>(ujr::native_access::JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));
        if (media_collector->renderer_created && media_collector->audio_output) {
            auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/IllegalStateException")); ujr::JniException::throw_if_pending(env);
            env->ThrowNew(type.get(), "Close the environment to destroy the renderer before its audio output"); ujr::JniException::throw_if_pending(env);
        }
#endif

#if UL_HAS(PROFILER)
        auto* collector = reinterpret_cast<ujr::PlatformCollector*>(ujr::native_access::JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));
        if (collector->renderer_created && collector->profiler) {
            auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/IllegalStateException")); ujr::JniException::throw_if_pending(env);
            env->ThrowNew(type.get(), "Close the environment to destroy the renderer before its platform profiler"); ujr::JniException::throw_if_pending(env);
        }
#endif
    });
}
JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeSetPerfettoProfiler(JNIEnv* raw, jobject self, jstring path) {
    ujr::jni_entry_guard(raw, [&](auto env) {
#if UL_HAS(PROFILER)
        auto* collector = reinterpret_cast<ujr::PlatformCollector*>(ujr::native_access::JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));
        if (collector->renderer_created) throw std::runtime_error("Profiler must be installed before creating the renderer");
        auto text = ultralight::String(env.wrap_argument(path).require_non_null_argument("path").to_utf16()).utf8();
        std::shared_ptr<ultralight::Profiler> next(ultralight::CreateProfilerPerfetto(text.data()), ultralight::DestroyProfilerPerfetto);
        if (!next) {
            auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/UnsupportedOperationException")); ujr::JniException::throw_if_pending(env);
            env->ThrowNew(type.get(), "SDK Perfetto profiler is unavailable"); ujr::JniException::throw_if_pending(env);
        }
        ultralight::Platform::instance().set_profiler(next.get()); collector->profiler = std::move(next);
#else
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/UnsupportedOperationException")); ujr::JniException::throw_if_pending(env);
        env->ThrowNew(type.get(), "Perfetto profiler requires a Pro SDK with PROFILER enabled"); ujr::JniException::throw_if_pending(env);
#endif
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeSetAudioOutput(JNIEnv* raw, jobject self, jobject output) {
    ujr::jni_entry_guard(raw, [&](auto env) {
#if UL_HAS(MEDIA)
        auto* collector = reinterpret_cast<ujr::PlatformCollector*>(ujr::native_access::JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));
        if (collector->renderer_created) throw std::runtime_error("AudioOutput must be installed before creating the renderer");
        std::shared_ptr<ultralight::AudioOutput> next = output ? std::make_shared<ujr::AudioOutput>(env, env.wrap_argument(output).clone_as_global()) : nullptr;
        ultralight::Platform::instance().set_audio_output(next.get()); collector->audio_output = std::move(next);
#else
        if (output) {
            auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/UnsupportedOperationException")); ujr::JniException::throw_if_pending(env);
            env->ThrowNew(type.get(), "AudioOutput requires a Pro SDK with MEDIA enabled"); ujr::JniException::throw_if_pending(env);
        }
#endif
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeSetThreadFactory(JNIEnv* raw, jobject self, jobject factory) {
    ujr::jni_entry_guard(raw, [&](auto env) {
        auto* collector = reinterpret_cast<ujr::PlatformCollector*>(ujr::native_access::JNIUlPlatform::NATIVE_COLLECTOR.get(env, self));
        if (collector->renderer_created) throw std::runtime_error("ThreadFactory must be installed before creating the renderer");
        std::shared_ptr<ultralight::ThreadFactory> next = factory ? std::make_shared<ujr::ThreadFactory>(env, env.wrap_argument(factory).clone_as_global()) : nullptr;
        ultralight::Platform::instance().set_thread_factory(next.get()); collector->thread_factory = std::move(next);
    });
}
