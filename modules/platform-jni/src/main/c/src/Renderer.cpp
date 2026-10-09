#include "net_gamatron_ujr_api_config_UlClipboardReadPolicy_native_access.hpp"
#include "net_gamatron_ujr_api_config_UlColorScheme_native_access.hpp"
#include "net_gamatron_ujr_api_config_UlViewConfig_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlRenderer.h"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlSession_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlView_native_access.hpp"

#include <Ultralight/Renderer.h>
#include <Ultralight/platform/Platform.h>
#include "ujr/GPUDriver.hpp"
#include <vector>
#include <memory>
#include <cmath>
#include <Ultralight/View.h>

#include "ujr/Renderer.hpp"
#include "ujr/wrapper/listener/GCListener.hpp"
#include "ujr/Session.hpp"
#include "ujr/support/GC.hpp"
#include "ujr/util/JniEntryGuard.hpp"
#include "ujr/View.hpp"

namespace {
struct RendererTask {
    ujr::JniGlobalRef<jobject> task;
    explicit RendererTask(ujr::JniGlobalRef<jobject> task) : task(std::move(task)) {}
};
void run_renderer_task(void* data) {
    ujr::jni_callback_guard([&](auto env) {
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/Runnable")); ujr::JniException::throw_if_pending(env);
        auto run = env->GetMethodID(type.get(), "run", "()V"); ujr::JniException::throw_if_pending(env);
        env->CallVoidMethod(static_cast<RendererTask*>(data)->task.get(), run); ujr::JniException::throw_if_pending(env);
    });
}
void destroy_renderer_task(void* data) { delete static_cast<RendererTask*>(data); }
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativePostTask(JNIEnv* raw, jobject self, jobject task, jdouble delay, jboolean delayed) {
    ujr::jni_entry_guard(raw, [&](auto env) {
        auto* renderer = reinterpret_cast<ultralight::Renderer*>(ujr::native_access::JNIUlRenderer::HANDLE.get(env, self));
        auto data = std::make_unique<RendererTask>(env.wrap_argument(task).require_non_null_argument("task").clone_as_global());
        if (delayed) renderer->PostDelayedTask(delay, run_renderer_task, data.release(), destroy_renderer_task);
        else renderer->PostTask(run_renderer_task, data.release(), destroy_renderer_task);
    }, false); // Posting cannot invoke a task. Leave queued failures for the renderer's update boundary.
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeRefreshDisplay(JNIEnv *env, jobject self, jlong display_id) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlRenderer;
        if (display_id < 0 || display_id > UINT32_MAX) throw std::invalid_argument("Invalid display ID");
        reinterpret_cast<ultralight::Renderer *>(JNIUlRenderer::HANDLE.get(env, self))->RefreshDisplay(static_cast<uint32_t>(display_id));
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeCreateSession(
    JNIEnv *env, jobject self, jboolean is_persistent, jstring name
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlRenderer;

        auto j_name = env.wrap_argument(name);

        auto *renderer = reinterpret_cast<ultralight::Renderer *>(JNIUlRenderer::HANDLE.get(env, self));
        auto ul_session = renderer->CreateSession(is_persistent, j_name.to_utf16());

        auto session = ujr::Session::wrap(env, ul_session);
        return session.leak();
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeDefaultSession(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlRenderer;

        auto *renderer = reinterpret_cast<ultralight::Renderer *>(JNIUlRenderer::HANDLE.get(env, self));
        auto ul_session = renderer->default_session();

        auto session = ujr::Session::wrap(env, ul_session);
        return session.leak();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeCreateView(
    JNIEnv *env, jobject self, jint width, jint height, jobject config, jobject session
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlRenderer;
        using ujr::native_access::UlViewConfig;
        using ujr::native_access::JNIUlView;
        using ujr::native_access::JNIUlSession;

        auto j_config = env.wrap_argument(config);
        auto j_session = env.wrap_argument(session);

        ultralight::ViewConfig ul_config;
        ul_config.is_accelerated = UlViewConfig::IS_ACCELERATED.get(env, j_config);
        if (ul_config.is_accelerated && !ultralight::Platform::instance().gpu_driver()) {
            throw std::invalid_argument("Accelerated views require a GPUDriver; install it on UltralightPlatform before creating the renderer");
        }
        if (width <= 0 || height <= 0) {
            throw std::invalid_argument("View dimensions must be positive");
        }
        ul_config.is_transparent = UlViewConfig::IS_TRANSPARENT.get(env, j_config);
        ul_config.initial_device_scale = UlViewConfig::INITIAL_DEVICE_SCALE.get(env, j_config);
        ul_config.initial_focus = UlViewConfig::INITIAL_FOCUS.get(env, j_config);
        ul_config.enable_images = UlViewConfig::ENABLE_IMAGES.get(env, j_config);
        ul_config.enable_javascript = UlViewConfig::ENABLE_JAVASCRIPT.get(env, j_config);
        ul_config.font_family_standard = UlViewConfig::FONT_FAMILY_STANDARD.get(env, j_config)
                                             .require_non_null_argument("config.fontFamilyStandard")
                                             .to_utf16();
        ul_config.font_family_fixed = UlViewConfig::FONT_FAMILY_FIXED.get(env, j_config)
                                          .require_non_null_argument("config.fontFamilyFixed")
                                          .to_utf16();
        ul_config.font_family_serif = UlViewConfig::FONT_FAMILY_SERIF.get(env, j_config)
                                          .require_non_null_argument("config.fontFamilySerif")
                                          .to_utf16();
        ul_config.font_family_sans_serif = UlViewConfig::FONT_FAMILY_SANS_SERIF.get(env, j_config)
                                               .require_non_null_argument("config.fontFamilySansSerif")
                                               .to_utf16();
        auto userAgent = UlViewConfig::USER_AGENT.get(env, j_config).require_non_null_argument("config.userAgent").to_utf16();
        if (!userAgent.empty()) ul_config.user_agent = userAgent;

        auto displayId = UlViewConfig::DISPLAY_ID.get(env, j_config);
        if (displayId < 0 || displayId > UINT32_MAX) throw std::invalid_argument("Invalid displayId");
        ul_config.display_id = static_cast<uint32_t>(displayId);
        auto preferredColorScheme = UlViewConfig::PREFERRED_COLOR_SCHEME.get(env, j_config).require_non_null_argument("preferredColorScheme");
        if (preferredColorScheme == ujr::native_access::UlColorScheme::AUTO.get(env)) ul_config.preferred_color_scheme = ultralight::ColorScheme::Auto;
        else if (preferredColorScheme == ujr::native_access::UlColorScheme::LIGHT.get(env)) ul_config.preferred_color_scheme = ultralight::ColorScheme::Light;
        else if (preferredColorScheme == ujr::native_access::UlColorScheme::DARK.get(env)) ul_config.preferred_color_scheme = ultralight::ColorScheme::Dark;
        else throw std::invalid_argument("Invalid preferredColorScheme");
        auto backgroundColor = ultralight::String(UlViewConfig::BACKGROUND_COLOR.get(env, j_config) .require_non_null_argument("backgroundColor").to_utf16());
        if (!backgroundColor.empty()) {
            ul_config.background_color = ultralight::Color::Parse(backgroundColor);
            if (!ul_config.background_color) throw std::invalid_argument("Invalid backgroundColor");
        }
        ul_config.enable_compositor = UlViewConfig::ENABLE_COMPOSITOR.get(env, j_config);
        ul_config.enable_compositor_debug_info = UlViewConfig::ENABLE_COMPOSITOR_DEBUG_INFO.get(env, j_config);
        ul_config.enable_canvas_filters = UlViewConfig::ENABLE_CANVAS_FILTERS.get(env, j_config);
        ul_config.match_native_editing_behavior = UlViewConfig::MATCH_NATIVE_EDITING_BEHAVIOR.get(env, j_config);
        auto clipboardReadPolicy = UlViewConfig::CLIPBOARD_READ_POLICY.get(env, j_config).require_non_null_argument("clipboardReadPolicy");
        if (clipboardReadPolicy == ujr::native_access::UlClipboardReadPolicy::DENY.get(env)) ul_config.clipboard_read_policy = ultralight::ClipboardReadPolicy::Deny;
        else if (clipboardReadPolicy == ujr::native_access::UlClipboardReadPolicy::ALLOW_FOR_APP_CONTENT.get(env)) ul_config.clipboard_read_policy = ultralight::ClipboardReadPolicy::AllowForAppContent;
        else if (clipboardReadPolicy == ujr::native_access::UlClipboardReadPolicy::ALLOW.get(env)) ul_config.clipboard_read_policy = ultralight::ClipboardReadPolicy::Allow;
        else throw std::invalid_argument("Invalid clipboardReadPolicy");
        ul_config.enable_hidden_timer_throttling = UlViewConfig::ENABLE_HIDDEN_TIMER_THROTTLING.get(env, j_config);
        auto maxRenderFps = UlViewConfig::MAX_RENDER_FPS.get(env, j_config);
        if (maxRenderFps < 0 || maxRenderFps > UINT32_MAX) throw std::invalid_argument("Invalid maxRenderFps");
        ul_config.max_render_fps = static_cast<uint32_t>(maxRenderFps);
        ul_config.javascript_can_open_windows_automatically = UlViewConfig::JAVASCRIPT_CAN_OPEN_WINDOWS_AUTOMATICALLY.get(env, j_config);
        ul_config.allow_universal_access_from_file_urls = UlViewConfig::ALLOW_UNIVERSAL_ACCESS_FROM_FILE_URLS.get(env, j_config);
        ul_config.font_family_cursive = UlViewConfig::FONT_FAMILY_CURSIVE.get(env, j_config) .require_non_null_argument("fontFamilyCursive").to_utf16();
        ul_config.font_family_fantasy = UlViewConfig::FONT_FAMILY_FANTASY.get(env, j_config) .require_non_null_argument("fontFamilyFantasy").to_utf16();
        ul_config.font_family_pictograph = UlViewConfig::FONT_FAMILY_PICTOGRAPH.get(env, j_config) .require_non_null_argument("fontFamilyPictograph").to_utf16();
        auto fontSizeDefault = UlViewConfig::FONT_SIZE_DEFAULT.get(env, j_config);
        if (fontSizeDefault < 0 || fontSizeDefault > UINT32_MAX) throw std::invalid_argument("Invalid fontSizeDefault");
        ul_config.font_size_default = static_cast<uint32_t>(fontSizeDefault);
        auto fontSizeFixed = UlViewConfig::FONT_SIZE_FIXED.get(env, j_config);
        if (fontSizeFixed < 0 || fontSizeFixed > UINT32_MAX) throw std::invalid_argument("Invalid fontSizeFixed");
        ul_config.font_size_fixed = static_cast<uint32_t>(fontSizeFixed);

        auto *renderer = reinterpret_cast<ultralight::Renderer *>(JNIUlRenderer::HANDLE.get(env, self));

        ultralight::RefPtr<ultralight::Session> ul_session = nullptr;

        if (j_session.is_valid()) {
            auto *session_ref = reinterpret_cast<ultralight::Session *>(JNIUlSession::HANDLE.get(env, j_session));
            ul_session = ultralight::RefPtr(session_ref);
        }

        auto view_ref = renderer->CreateView(width, height, ul_config, std::move(ul_session));
        return ujr::View::wrap(env, std::move(view_ref)).leak();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeUpdate(JNIEnv *env, jobject self) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlRenderer;

        auto *renderer = reinterpret_cast<ultralight::Renderer *>(JNIUlRenderer::HANDLE.get(env, self));
        renderer->Update();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeRender(JNIEnv *env, jobject self) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlRenderer;

        auto *renderer = reinterpret_cast<ultralight::Renderer *>(JNIUlRenderer::HANDLE.get(env, self));
        renderer->Render();
        if (auto *driver = dynamic_cast<ujr::GPUDriver *>(ultralight::Platform::instance().gpu_driver())) driver->rethrowFailure(env.operator->());
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeRenderOnly(JNIEnv *env, jobject self, jobjectArray views) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlRenderer;
        using ujr::native_access::JNIUlView;

        auto *renderer = reinterpret_cast<ultralight::Renderer *>(JNIUlRenderer::HANDLE.get(env, self));

        auto view_count = env->GetArrayLength(views);
        std::vector<ultralight::View *> view_handles(view_count);

        for (jsize i = 0; i < view_count; i++) {
            auto j_view = ujr::JniLocalRef<jobject>::wrap(env, env->GetObjectArrayElement(views, i));
            auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, j_view));

            view_handles[i] = view;
        }

        #if defined(_MSC_VER)
#pragma warning(push)
#pragma warning(disable: 4996)
#else
#pragma GCC diagnostic push
#pragma GCC diagnostic ignored "-Wdeprecated-declarations"
#endif
        renderer->RenderOnly(view_handles.data(), view_count);
#if defined(_MSC_VER)
#pragma warning(pop)
#else
#pragma GCC diagnostic pop
#endif
        if (auto *driver = dynamic_cast<ujr::GPUDriver *>(ultralight::Platform::instance().gpu_driver())) driver->rethrowFailure(env.operator->());
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativePurgeMemory(JNIEnv *env, jobject self) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlRenderer;

        auto *renderer = reinterpret_cast<ultralight::Renderer *>(JNIUlRenderer::HANDLE.get(env, self));
        renderer->PurgeMemory();
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeLogMemoryUsage(JNIEnv *env, jobject self) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlRenderer;

        auto *renderer = reinterpret_cast<ultralight::Renderer *>(JNIUlRenderer::HANDLE.get(env, self));
        renderer->LogMemoryUsage();
    });
}

JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeStartRemoteInspectorServer(
    JNIEnv *env, jobject self, jstring address, jint port
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlRenderer;

        auto j_address = env.wrap_argument(address);
        auto address_str = j_address.to_utf8();

        auto *renderer = reinterpret_cast<ultralight::Renderer *>(JNIUlRenderer::HANDLE.get(env, self));
        return renderer->StartRemoteInspectorServer(address_str.data(), static_cast<uint16_t>(port));
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeSetGamepadDetails(
    JNIEnv *env, jobject self, jlong index, jstring id, jlong axis_count, jlong button_count
) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlRenderer;

        auto id_str = env.wrap_argument(id).require_non_null_argument("id").to_utf16();
        if (index < 0 || index > UINT32_MAX || axis_count < 0 || axis_count > UINT32_MAX || button_count < 0 || button_count > UINT32_MAX)
            throw std::invalid_argument("Gamepad index/count must be uint32");

        auto *renderer = reinterpret_cast<ultralight::Renderer *>(JNIUlRenderer::HANDLE.get(env, self));
        renderer->SetGamepadDetails(
            static_cast<uint32_t>(index),
            ultralight::String(id_str),
            static_cast<uint32_t>(axis_count),
            static_cast<uint32_t>(button_count)
        );
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeFireGamepadEvent(JNIEnv* raw, jobject self, jint type, jlong index) {
    ujr::jni_entry_guard(raw, [&](auto env) {
        if (index < 0 || index > UINT32_MAX) throw std::invalid_argument("Gamepad index must be uint32");
        ultralight::GamepadEvent event;
        switch (type) {
            case 0: event.type = ultralight::GamepadEvent::kType_GamepadConnected; break;
            case 1: event.type = ultralight::GamepadEvent::kType_GamepadDisconnected; break;
            default: throw std::invalid_argument("Invalid gamepad event type");
        }
        event.index = static_cast<uint32_t>(index);
        reinterpret_cast<ultralight::Renderer*>(ujr::native_access::JNIUlRenderer::HANDLE.get(env, self))->FireGamepadEvent(event);
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeFireGamepadAxisEvent(JNIEnv* raw, jobject self, jlong index, jlong axis, jdouble value) {
    ujr::jni_entry_guard(raw, [&](auto env) {
        if (index < 0 || index > UINT32_MAX || axis < 0 || axis > UINT32_MAX) throw std::invalid_argument("Gamepad index must be uint32");
        if (!std::isfinite(value) || value < -1 || value > 1) throw std::invalid_argument("Invalid gamepad axis value");
        ultralight::GamepadAxisEvent event;
        event.index = static_cast<uint32_t>(index); event.axis_index = static_cast<uint32_t>(axis); event.value = value;
        reinterpret_cast<ultralight::Renderer*>(ujr::native_access::JNIUlRenderer::HANDLE.get(env, self))->FireGamepadAxisEvent(event);
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeFireGamepadButtonEvent(JNIEnv* raw, jobject self, jlong index, jlong button, jdouble value) {
    ujr::jni_entry_guard(raw, [&](auto env) {
        if (index < 0 || index > UINT32_MAX || button < 0 || button > UINT32_MAX) throw std::invalid_argument("Gamepad index must be uint32");
        if (!std::isfinite(value) || value < 0 || value > 1) throw std::invalid_argument("Invalid gamepad button value");
        ultralight::GamepadButtonEvent event;
        event.index = static_cast<uint32_t>(index); event.button_index = static_cast<uint32_t>(button); event.value = value;
        reinterpret_cast<ultralight::Renderer*>(ujr::native_access::JNIUlRenderer::HANDLE.get(env, self))->FireGamepadButtonEvent(event);
    });
}

namespace ujr {
    JniLocalRef<jobject> Renderer::wrap(const JniEnv &env, ultralight::RefPtr<ultralight::Renderer> renderer) {
        using ujr::native_access::JNIUlRenderer;

        auto jni_renderer_ref = JNIUlRenderer::CLAZZ.alloc_object(env);
        auto *renderer_ref = renderer.LeakRef();
        try {
            JNIUlRenderer::HANDLE.set(env, jni_renderer_ref, reinterpret_cast<jlong>(renderer_ref));
            JNIUlRenderer::IDENTITY.set(env, jni_renderer_ref, reinterpret_cast<jlong>(renderer_ref));
            auto collector = std::make_unique<ujr::RendererCollector>(renderer_ref);
            JNIUlRenderer::COLLECTOR.set(env, jni_renderer_ref, reinterpret_cast<jlong>(collector.get()));
            ujr::GCSupport::attach_collector(env, jni_renderer_ref, collector.get());
            collector.release();
            return jni_renderer_ref;
        } catch (...) {
            renderer_ref->Release();
            throw;
        }
    }

    RendererCollector::RendererCollector(ultralight::Renderer *renderer)
        : renderer(renderer) {}

    void RendererCollector::collect() {
#if UL_HAS(GC_LISTENER)
        renderer->set_gc_listener(nullptr);
        gc_listener.reset();
#endif
        // Drain SDK caches on the renderer owner thread before JVM/native thread teardown.
        renderer->PurgeMemory();
        renderer->Release();
    }
} // namespace ujr

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeSetGCListener(JNIEnv* raw, jobject self, jobject listener) {
    ujr::jni_entry_guard(raw, [&](auto env) {
#if UL_HAS(GC_LISTENER)
        auto* renderer = reinterpret_cast<ultralight::Renderer*>(ujr::native_access::JNIUlRenderer::HANDLE.get(env, self));
        auto* collector = reinterpret_cast<ujr::RendererCollector*>(ujr::native_access::JNIUlRenderer::COLLECTOR.get(env, self));
        auto next = listener ? std::make_shared<ujr::GCListener>(env.wrap_argument(listener).clone_as_global()) : nullptr;
        renderer->set_gc_listener(next.get()); collector->gc_listener = std::move(next);
#else
        if (listener) {
            auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/UnsupportedOperationException")); ujr::JniException::throw_if_pending(env);
            env->ThrowNew(type.get(), "GCListener requires a Pro SDK with GC_LISTENER enabled"); ujr::JniException::throw_if_pending(env);
        }
#endif
    });
}
JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_nativeGCStatus(JNIEnv* raw, jobject self) {
    return ujr::jni_entry_guard(raw, [&](auto env) -> jobject {
#if UL_HAS(GC_LISTENER)
        auto info = reinterpret_cast<ultralight::Renderer*>(ujr::native_access::JNIUlRenderer::HANDLE.get(env, self))->gc_status();
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/api/listener/UltralightGCInfo")); ujr::JniException::throw_if_pending(env);
        auto constructor = env->GetMethodID(type.get(), "<init>", "(DDJ)V"); ujr::JniException::throw_if_pending(env);
        auto result = env->NewObject(type.get(), constructor, info.pressure, info.time_since_last_collect_ms, static_cast<jlong>(info.heap_bytes)); ujr::JniException::throw_if_pending(env); return result;
#else
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/UnsupportedOperationException")); ujr::JniException::throw_if_pending(env);
        env->ThrowNew(type.get(), "GC status requires a Pro SDK with GC_LISTENER enabled"); ujr::JniException::throw_if_pending(env); return nullptr;
#endif
    });
}
