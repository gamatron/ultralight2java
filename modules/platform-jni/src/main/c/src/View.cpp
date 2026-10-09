#include "net_gamatron_ujr_api_event_UlKeyEvent_native_access.hpp"
#include "net_gamatron_ujr_api_event_UlKeyEventModifiers_native_access.hpp"
#include "net_gamatron_ujr_api_event_UlKeyEventType_native_access.hpp"
#include "net_gamatron_ujr_api_event_UlMouseButton_native_access.hpp"
#include "net_gamatron_ujr_api_event_UlMouseEvent_native_access.hpp"
#include "net_gamatron_ujr_api_event_UlMouseEventType_native_access.hpp"
#include "net_gamatron_ujr_api_event_UlScrollEvent_native_access.hpp"
#include "net_gamatron_ujr_api_event_UlScrollEventType_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_exception_JniJavaScriptException_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlBitmapSurface_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlView.h"
#include <Ultralight/CAPI/CAPI_JSClass.h>
#include "ujr/wrapper/listener/TransferListeners.hpp"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlView_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSGlobalContext_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_wrapper_listener_JNIUlLoadListenerNative_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_wrapper_listener_JNIUlViewListenerNative_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_wrapper_surface_JNIUlSurface_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_wrapper_surface_JNIUlSurfaceNative_native_access.hpp"

#include <Ultralight/View.h>
#include <Ultralight/CAPI/CAPI_DOMTriggers.h>
#include <Ultralight/CAPI/CAPI_DOMData.h>
#include "ujr/DOMJavaScriptAPI.hpp"
#include <cstring>
#include <vector>

#include <memory>
#include <stdexcept>
#include <utility>

#include "ujr/util/JniClass.hpp"
#include "ujr/util/JniEntryGuard.hpp"
#include "ujr/util/JniMethod.hpp"
#include "ujr/util/JniRef.hpp"
#include "ujr/View.hpp"
#include "ujr/DOMCallbacks.hpp"
#include "ujr/wrapper/listener/LoadListener.hpp"
#include "ujr/wrapper/listener/ViewListener.hpp"
#include "ujr/wrapper/listener/EditorListener.hpp"
#include "ujr/wrapper/surface/Surface.hpp"

JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeDOMDocument(JNIEnv* env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        return reinterpret_cast<jlong>(view->GetDOMDocument());
    });
}

JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeJSContext(JNIEnv* env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        return reinterpret_cast<jlong>(view->GetJSContext());
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeEditorBounds(JNIEnv* raw, jobject self, jint kind, jlong index) {
    return ujr::jni_entry_guard(raw, [&](auto env) -> jobject {
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        ultralight::Rect rect{};
        switch (kind) {
            case 0: rect = view->editor()->GetCaretBounds(); break;
            case 1: rect = view->editor()->GetCompositionBounds(); break;
            case 2:
                if (index < 0 || index > UINT32_MAX) throw std::invalid_argument("Invalid composition character index");
                rect = view->editor()->GetCompositionCharacterBounds(static_cast<uint32_t>(index)); break;
            default: throw std::invalid_argument("Invalid editor bounds query");
        }
        return dom_value(env, "net/gamatron/ujr/api/math/FloatRect", "(FFFF)V", rect.left, rect.top, rect.right, rect.bottom);
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeEditorOffsets(JNIEnv* raw, jobject self, jboolean composition) {
    return ujr::jni_entry_guard(raw, [&](auto env) -> jobject {
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        uint32_t start = 0, end = 0;
        bool success = composition ? view->editor()->GetCompositionOffsets(start, end) : view->editor()->GetSelectionOffsets(start, end);
        if (!success) return nullptr;
        return dom_value(env, "net/gamatron/ujr/api/editor/CompositionRange", "(JJ)V", static_cast<jlong>(start), static_cast<jlong>(end));
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeSetEditorListener(JNIEnv* raw, jobject self, jobject listener) {
    ujr::jni_entry_guard(raw, [&](auto env) {
        auto* collector = reinterpret_cast<ujr::ViewCollector*>(ujr::native_access::JNIUlView::NATIVE_COLLECTOR.get(env, self));
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        auto next = listener ? std::make_shared<ujr::EditorListener>(env.wrap_argument(listener).clone_as_global()) : nullptr;
        auto previous = collector->editor_listener;
        collector->editor_listener = next;
        view->set_editor_listener(next.get());
    });
}
JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeSetDownloadListener(JNIEnv* raw, jobject self, jobject listener) {
    ujr::jni_entry_guard(raw, [&](auto env) {
        auto* collector = reinterpret_cast<ujr::ViewCollector*>(ujr::native_access::JNIUlView::NATIVE_COLLECTOR.get(env, self));
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        auto next = listener ? std::make_shared<ujr::DownloadListener>(env.wrap_argument(listener).clone_as_global()) : nullptr;
        auto previous = collector->download_listener; collector->download_listener = next; view->set_download_listener(next.get());
    });
}
JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeSetNetworkListener(JNIEnv* raw, jobject self, jobject listener) {
    ujr::jni_entry_guard(raw, [&](auto env) {
#if UL_EDITION(FREE)
        if (listener) {
            auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/UnsupportedOperationException")); ujr::JniException::throw_if_pending(env);
            env->ThrowNew(type.get(), "NetworkListener is unavailable in the Free SDK"); ujr::JniException::throw_if_pending(env);
        }
#endif
        auto* collector = reinterpret_cast<ujr::ViewCollector*>(ujr::native_access::JNIUlView::NATIVE_COLLECTOR.get(env, self));
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        auto next = listener ? std::make_shared<ujr::NetworkListener>(env.wrap_argument(listener).clone_as_global()) : nullptr;
        auto previous = collector->network_listener; collector->network_listener = next; view->set_network_listener(next.get());
    });
}

JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeSetComposition(JNIEnv* raw, jobject self, jstring text, jobjectArray segments, jlong start, jlong end) {
    return ujr::jni_entry_guard(raw, [&](auto env) -> jboolean {
        if (start < 0 || end < start || end > UINT32_MAX) throw std::invalid_argument("Invalid composition selection");
        auto value = ultralight::String(env.wrap_argument(text).require_non_null_argument("text").to_utf16());
        std::vector<ultralight::CompositionSegment> native_segments;
        if (segments) {
            auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/api/editor/CompositionSegment")); ujr::JniException::throw_if_pending(env);
            auto range = env->GetMethodID(type.get(), "range", "()Lnet/gamatron/ujr/api/editor/CompositionRange;"); ujr::JniException::throw_if_pending(env);
            auto underline = env->GetMethodID(type.get(), "underlineColor", "()Lnet/gamatron/ujr/api/dom/DomColor;"); ujr::JniException::throw_if_pending(env);
            auto background = env->GetMethodID(type.get(), "backgroundColor", "()Lnet/gamatron/ujr/api/dom/DomColor;"); ujr::JniException::throw_if_pending(env);
            auto thick = env->GetMethodID(type.get(), "thick", "()Z"); ujr::JniException::throw_if_pending(env);
            auto range_type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/api/editor/CompositionRange")); ujr::JniException::throw_if_pending(env);
            auto begin = env->GetMethodID(range_type.get(), "start", "()J"); ujr::JniException::throw_if_pending(env);
            auto finish = env->GetMethodID(range_type.get(), "end", "()J"); ujr::JniException::throw_if_pending(env);
            auto count = env->GetArrayLength(segments); ujr::JniException::throw_if_pending(env);
            native_segments.reserve(count);
            for (jsize i = 0; i < count; i++) {
                auto segment = ujr::JniLocalRef<jobject>::wrap(env, env->GetObjectArrayElement(segments, i)); ujr::JniException::throw_if_pending(env);
                segment.require_non_null_argument("segment");
                auto selected = ujr::JniLocalRef<jobject>::wrap(env, env->CallObjectMethod(segment.get(), range)); ujr::JniException::throw_if_pending(env);
                auto a = env->CallLongMethod(selected.get(), begin); ujr::JniException::throw_if_pending(env);
                auto b = env->CallLongMethod(selected.get(), finish); ujr::JniException::throw_if_pending(env);
                if (a < 0 || b < a || b > UINT32_MAX) throw std::invalid_argument("Invalid composition segment range");
                auto line = ujr::JniLocalRef<jobject>::wrap(env, env->CallObjectMethod(segment.get(), underline)); ujr::JniException::throw_if_pending(env);
                auto fill = ujr::JniLocalRef<jobject>::wrap(env, env->CallObjectMethod(segment.get(), background)); ujr::JniException::throw_if_pending(env);
                auto heavy = env->CallBooleanMethod(segment.get(), thick); ujr::JniException::throw_if_pending(env);
                native_segments.push_back({{static_cast<uint32_t>(a), static_cast<uint32_t>(b)}, ultralight::Color(dom_color_from_java(env, line.get())), ultralight::Color(dom_color_from_java(env, fill.get())), heavy == JNI_TRUE});
            }
        }
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        return view->editor()->SetComposition(value, segments ? native_segments.data() : nullptr, native_segments.size(), {static_cast<uint32_t>(start), static_cast<uint32_t>(end)});
    });
}

extern "C" JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_dom_JNIDomJSCallbacks_destroyPromiseValue(JNIEnv* raw, jclass, jlong handle) {
    ujr::jni_entry_guard(raw, [&](auto) { ulDestroyJSValue(reinterpret_cast<ULJSValue>(handle)); }, false);
}
extern "C" JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_dom_JNIDomJSCallbacks_destroyPromiseResolver(JNIEnv* raw, jclass, jlong handle) {
    ujr::jni_entry_guard(raw, [&](auto) { ulDestroyJSPromiseResolver(reinterpret_cast<ULJSPromiseResolver>(handle)); }, false);
}
JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeCreateJSAPI(JNIEnv* raw, jobject, jstring root) {
    return ujr::jni_entry_guard(raw, [&](auto env) {
        auto text = dom_js_api_string(env, root, "rootPath");
        return reinterpret_cast<jlong>(ulCreateJSAPI(text.data()));
    });
}
JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeCreateJSClass(JNIEnv* raw, jobject, jstring name) {
    return ujr::jni_entry_guard(raw, [&](auto env) {
        auto text = dom_js_api_string(env, name, "name");
        return reinterpret_cast<jlong>(ulCreateJSClass(text.data()));
    });
}
JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeAttachJSAPI(JNIEnv* raw, jobject self, jlong api, jint flags, jobjectArray origins) {
    return ujr::jni_entry_guard(raw, [&](auto env) {
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        DomStringArray rules(env, origins);
        return view->AttachJSAPI(reinterpret_cast<ULJSAPI>(api), static_cast<unsigned>(flags), rules.values.data(), rules.values.size());
    });
}
JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeDetachJSAPI(JNIEnv* raw, jobject self, jlong api) {
    ujr::jni_entry_guard(raw, [&](auto env) {
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        view->DetachJSAPI(reinterpret_cast<ULJSAPI>(api));
    });
}
JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeSetJSAPIInjectionFilter(JNIEnv* raw, jobject self, jobject filter) {
    ujr::jni_entry_guard(raw, [&](auto env) {
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        auto data = filter ? std::make_unique<DomCallback>(env.wrap_argument(filter).clone_as_global()) : nullptr;
        view->SetJSAPIInjectionFilter(filter ? dom_js_api_filter : nullptr, data.release(), dom_destroy_callback);
    });
}
JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeCreateDOMTriggers(JNIEnv* env, jobject) {
    return ujr::jni_entry_guard(env, [&](auto) { return reinterpret_cast<jlong>(ulCreateDOMTriggers()); });
}
JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeSetDOMTriggersInjectionFilter(JNIEnv* raw, jobject self, jobject filter) {
    ujr::jni_entry_guard(raw, [&](auto env) {
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        auto callback = filter ? std::make_unique<DomCallback>(env.wrap_argument(filter).clone_as_global()) : nullptr;
        view->SetDOMTriggersInjectionFilter(filter ? dom_injection_filter : nullptr, callback.release(), dom_destroy_callback);
    });
}
JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeAttachDOMTriggers(JNIEnv* raw, jobject self, jlong triggers, jint flags, jobjectArray origins) {
    return ujr::jni_entry_guard(raw, [&](auto env) {
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        std::vector<ultralight::String8> strings;
        std::vector<const char*> rules;
        auto count = env->GetArrayLength(origins);
        strings.reserve(count); rules.reserve(count);
        for (jsize i = 0; i < count; ++i) {
            auto rule = ujr::JniLocalRef<jstring>::wrap(env, static_cast<jstring>(env->GetObjectArrayElement(origins, i)));
            strings.push_back(ultralight::String(rule.require_non_null_argument("origin rule").to_utf16()).utf8());
            rules.push_back(strings.back().data());
        }
        return view->AttachDOMTriggers(reinterpret_cast<ULDOMTriggers>(triggers), static_cast<unsigned>(flags), rules.data(), rules.size());
    });
}
JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeDetachDOMTriggers(JNIEnv* raw, jobject self, jlong triggers) {
    ujr::jni_entry_guard(raw, [&](auto env) {
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        view->DetachDOMTriggers(reinterpret_cast<ULDOMTriggers>(triggers));
    });
}

JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeCreateDOMDataTypeBuilder(JNIEnv* raw, jobject, jstring name) {
    return ujr::jni_entry_guard(raw, [&](auto env) {
        auto text = ultralight::String(env.wrap_argument(name).require_non_null_argument("name").to_utf16()).utf8();
        if (text.length() && std::memchr(text.data(), 0, text.length())) throw std::invalid_argument("Embedded NUL in type name");
        return reinterpret_cast<jlong>(ulCreateDOMDataTypeBuilder(text.data()));
    });
}
JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeCreateDOMDataContext(JNIEnv* raw, jobject) {
    return ujr::jni_entry_guard(raw, [&](const auto&) { return reinterpret_cast<jlong>(ulCreateDOMDataContext()); });
}
JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeCreateDOMDataContextThreadSafe(JNIEnv* raw, jobject) {
    return ujr::jni_entry_guard(raw, [&](const auto&) { return reinterpret_cast<jlong>(ulCreateDOMDataContextThreadSafe()); });
}
JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeAttachDOMDataContext(JNIEnv* raw, jobject self, jlong context, jint flags, jobjectArray origins, jobject attachment) {
    return ujr::jni_entry_guard(raw, [&](auto env) {
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        std::vector<ultralight::String8> strings;
        std::vector<const char*> rules;
        auto count = env->GetArrayLength(origins);
        strings.reserve(static_cast<size_t>(count)); rules.reserve(static_cast<size_t>(count));
        for (jsize i = 0; i < count; ++i) {
            auto rule = ujr::JniLocalRef<jstring>::wrap(env, static_cast<jstring>(env->GetObjectArrayElement(origins, i)));
            ujr::JniException::throw_if_pending(env);
            strings.push_back(ultralight::String(rule.require_non_null_argument("origin rule").to_utf16()).utf8());
            auto& text = strings.back();
            if (text.length() && std::memchr(text.data(), 0, text.length())) throw std::invalid_argument("Embedded NUL in origin rule");
            rules.push_back(text.data());
        }
        auto* collector = reinterpret_cast<ujr::ViewCollector*>(ujr::native_access::JNIUlView::NATIVE_COLLECTOR.get(env, self));
        bool added = collector->track_dom_attachment(env, reinterpret_cast<ULDOMDataContext>(context), attachment);
        bool attached = view->AttachDOMDataContext(reinterpret_cast<ULDOMDataContext>(context), static_cast<unsigned>(flags), rules.data(), rules.size());
        if (!attached && added) collector->remove_dom_attachment(env, attachment);
        return attached;
    });
}
JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeDetachDOMDataContext(JNIEnv* raw, jobject self, jlong context, jobject attachment) {
    ujr::jni_entry_guard(raw, [&](auto env) {
        auto* view = reinterpret_cast<ultralight::View*>(ujr::native_access::JNIUlView::HANDLE.get(env, self));
        view->DetachDOMDataContext(reinterpret_cast<ULDOMDataContext>(context));
        auto* collector = reinterpret_cast<ujr::ViewCollector*>(ujr::native_access::JNIUlView::NATIVE_COLLECTOR.get(env, self));
        collector->remove_dom_attachment(env, attachment);
    });
}

namespace ujr {
    bool ViewCollector::track_dom_attachment(JniEnv env, ULDOMDataContext context, jobject token) {
        for (const auto& item : dom_attachments) if (env->IsSameObject(item.token.get(), token)) return false;
        auto global = env.wrap_argument(token).require_non_null_argument("DOM attachment").clone_as_global();
        auto borrowed = ulCreateDOMDataContextBorrowedRef(context);
        try { dom_attachments.push_back({borrowed, std::move(global)}); }
        catch (...) { ulDestroyDOMDataContext(borrowed); throw; }
        return true;
    }
    void ViewCollector::remove_dom_attachment(const JniEnv& env, jobject token) {
        if (!token) return;
        for (auto item = dom_attachments.begin(); item != dom_attachments.end(); ++item) {
            if (!env->IsSameObject(item->token.get(), token)) continue;
            auto type = JniLocalRef<jclass>::wrap(env, env->GetObjectClass(token)); JniException::throw_if_pending(env);
            auto field = env->GetFieldID(type.get(), "attached", "Z"); JniException::throw_if_pending(env);
            env->SetBooleanField(token, field, JNI_FALSE); JniException::throw_if_pending(env);
            ulDestroyDOMDataContext(item->context); dom_attachments.erase(item); return;
        }
    }
    namespace {
        JniClass<"java/util/Set"> SET_CLASS;
        JniInstanceMethod<decltype(SET_CLASS), "toArray", jobjectArray> SET_TO_ARRAY(SET_CLASS);
    } // namespace

    JniLocalRef<jobject> View::wrap(const JniEnv &env, ultralight::RefPtr<ultralight::View> view) {
        using ujr::native_access::JNIUlView;

        auto j_view = JNIUlView::CLAZZ.alloc_object(env);
        auto *view_ref = view.LeakRef();
        try {
            JNIUlView::HANDLE.set(env, j_view, reinterpret_cast<jlong>(view_ref));
            JNIUlView::IDENTITY.set(env, j_view, reinterpret_cast<jlong>(view_ref));
            auto collector = std::make_unique<ujr::ViewCollector>(view_ref);
            JNIUlView::NATIVE_COLLECTOR.set(env, j_view, reinterpret_cast<jlong>(collector.get()));
            ujr::GCSupport::attach_collector(env, j_view, collector.get());
            collector.release();
            return j_view;
        } catch (...) {
            view_ref->Release();
            throw;
        }
    }

    LockedJSContextCollector::LockedJSContextCollector(ultralight::RefPtr<ultralight::JSContext> context)
        : context(std::move(context)) {}

    void LockedJSContextCollector::collect() { context = nullptr; }
} // namespace ujr

JNIEXPORT jbyteArray JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeRenderTarget(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) -> jbyteArray {
        using ujr::native_access::JNIUlView;
        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        if (!view->is_accelerated()) throw std::runtime_error("renderTarget requires an accelerated view");
        auto target = view->render_target();
        auto data = env->NewByteArray(sizeof(target));
        if (data) env->SetByteArrayRegion(data, 0, sizeof(target), reinterpret_cast<const jbyte *>(&target));
        return data;
    });
}

JNIEXPORT jstring JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeUrl(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        return ujr::JniLocalRef<jstring>::from_utf16(env, view->url().utf16()).leak();
    });
}

JNIEXPORT jstring JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeTitle(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        return ujr::JniLocalRef<jstring>::from_utf16(env, view->title().utf16()).leak();
    });
}

JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeWidth(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        return view->width();
    });
}

JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeHeight(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        return view->height();
    });
}

JNIEXPORT jdouble JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeDeviceScale(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        return view->device_scale();
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeSetDeviceScale(JNIEnv *env, jobject self, jdouble scale) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        view->set_device_scale(scale);
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeIsAccelerated(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        return view->is_accelerated();
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeIsTransparent(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        return view->is_transparent();
    });
}

JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeIsLoading(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        return view->is_loading();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeSurface(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) -> jobject {
        using ujr::native_access::JNIUlView;
        using ujr::native_access::JNIUlSurface;
        using ujr::native_access::JNIUlSurfaceNative;
        using ujr::native_access::JNIUlBitmapSurface;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        auto *surface = view->surface();

        if (surface == nullptr) {
            // View has no surface
            return static_cast<jobject>(nullptr);
        }

        // Test if the surface is a JNI surface
        // SDK Linux RTTI uses libc++ while this JNI build uses libstdc++.
        // Exact type comparison avoids cross-runtime dynamic_cast traversal.
        auto *jni_surface = typeid(*surface) == typeid(ujr::Surface)
            ? static_cast<ujr::Surface *>(surface) : nullptr;
        if (jni_surface) {
            // Surface is a JNI surface, return the Java object
            return jni_surface->get_j_surface();
        }

        // We have to construct a Java surface wrapper
        auto jni_surface_factory_ref = ujr::JniLocalRef<jobject>::null(env);

        // Special case: Bitmap surface
        if (typeid(*surface) == typeid(ultralight::BitmapSurface)) {
            jni_surface_factory_ref = JNIUlBitmapSurface::CLAZZ.alloc_object(env);
        } else {
            jni_surface_factory_ref = JNIUlSurfaceNative::CLAZZ.alloc_object(env);
        }
        JNIUlSurfaceNative::HANDLE.set(env, jni_surface_factory_ref, reinterpret_cast<jlong>(surface));
        JNIUlSurfaceNative::OWNER.set(env, jni_surface_factory_ref, env.wrap_argument(self));

        return jni_surface_factory_ref.leak();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeLoadHTML(
    JNIEnv *env, jobject self, jstring html, jstring url, jboolean add_to_history
) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto j_html = env.wrap_argument(html).require_non_null_argument("html");
        auto j_url = env.wrap_argument(url).require_non_null_argument("url");

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));

        view->LoadHTML(j_html.to_utf16(), j_url.to_utf16(), add_to_history);
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeLoadURL(JNIEnv *env, jobject self, jstring url) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto j_url = env.wrap_argument(url).require_non_null_argument("url");

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));

        view->LoadURL(j_url.to_utf16());
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeResize(JNIEnv *env, jobject self, jlong width, jlong height) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));

        view->Resize(static_cast<uint32_t>(width), static_cast<uint32_t>(height));
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeLockJSContext(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) -> jobject {
        using ujr::native_access::JNIJSCJSContext;
        using ujr::native_access::JNIJSCJSGlobalContext;
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        auto locked_context = view->LockJSContext();
        if (!locked_context) throw std::runtime_error("Failed to lock the view JavaScript context");

        auto j_context = JNIJSCJSGlobalContext::CLAZZ.alloc_object(env);
        auto collector = std::make_unique<ujr::LockedJSContextCollector>(locked_context);
        auto context = locked_context->ctx();
        JNIJSCJSContext::HANDLE.set(env, j_context, reinterpret_cast<jlong>(context));
        JNIJSCJSContext::IDENTITY.set(env, j_context, reinterpret_cast<jlong>(context));
        JNIJSCJSGlobalContext::COLLECTOR.set(env, j_context, reinterpret_cast<jlong>(collector.get()));
        ujr::GCSupport::attach_collector(env, j_context, collector.get());
        collector.release();
        return j_context.leak();
    });
}

JNIEXPORT jstring JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeEvaluateScript(JNIEnv *env, jobject self, jstring script) {
    return ujr::jni_entry_guard(env, [&](auto env) -> jstring {
        using ujr::native_access::JNIUlView;
        using ujr::native_access::JniJavaScriptException;

        auto j_script = env.wrap_argument(script).require_non_null_argument("script");

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));

        ultralight::String exception;
        ultralight::String result = view->EvaluateScript(j_script.to_utf16(), &exception);
        // A failed Java setter also makes the SDK reject the assignment. Preserve
        // the original Java failure before constructing that fallback script error.
        ujr::CallbackFailure::rethrow();

        if (!exception.empty()) {
            auto j_exception = JniJavaScriptException::CONSTRUCTOR.invoke(
                env,
                ujr::JniLocalRef<jstring>::from_utf16(env, exception.utf16())
            );

            env->Throw(j_exception);
            return nullptr;
        }

        return ujr::JniLocalRef<jstring>::from_utf16(env, result.utf16()).leak();
    });
}

JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeCanGoBack(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        return view->CanGoBack();
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeCanGoForward(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        return view->CanGoForward();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeGoBack(JNIEnv *env, jobject self) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        view->GoBack();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeGoForward(JNIEnv *env, jobject self) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        view->GoForward();
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeGoToHistoryOffset(JNIEnv *env, jobject self, jint offset) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        view->GoToHistoryOffset(offset);
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeReload(JNIEnv *env, jobject self) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        view->Reload();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeStop(JNIEnv *env, jobject self) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        view->Stop();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeFocus(JNIEnv *env, jobject self) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        view->Focus();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeUnfocus(JNIEnv *env, jobject self) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        view->Unfocus();
    });
}

JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeHasFocus(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        return view->HasFocus();
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeHasInputFocus(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));

        return view->HasInputFocus();
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeFireKeyEvent(JNIEnv *env, jobject self, jobject event) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;
        using ujr::native_access::UlKeyEvent;
        using ujr::native_access::UlKeyEventType;
        using ujr::native_access::UlKeyEventModifiers;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));

        auto j_event = env.wrap_argument(event);

        ultralight::KeyEvent ul_event;

        auto j_type = UlKeyEvent::TYPE.get(env, j_event).require_non_null_argument("event.type");
        if (j_type == UlKeyEventType::DOWN.get(env)) {
            ul_event.type = ultralight::KeyEvent::kType_KeyDown;
        } else if (j_type == UlKeyEventType::UP.get(env)) {
            ul_event.type = ultralight::KeyEvent::kType_KeyUp;
        } else if (j_type == UlKeyEventType::RAW_DOWN.get(env)) {
            ul_event.type = ultralight::KeyEvent::kType_RawKeyDown;
        } else if (j_type == UlKeyEventType::CHAR.get(env)) {
            ul_event.type = ultralight::KeyEvent::kType_Char;
        } else {
            throw std::runtime_error("Invalid key event type");
        }

        ul_event.modifiers = 0;
        if (auto j_modifiers = UlKeyEvent::MODIFIERS.get(env, j_event); j_modifiers.is_valid()) {
            auto j_modifiers_array = ujr::SET_TO_ARRAY.invoke(env, j_modifiers);
            auto modifiers_size = env->GetArrayLength(j_modifiers_array);

            for (jint i = 0; i < modifiers_size; i++) {
                auto j_modifier = env.wrap_argument(env->GetObjectArrayElement(j_modifiers_array, i));
                if (j_modifier == UlKeyEventModifiers::ALT.get(env)) {
                    ul_event.modifiers |= ultralight::KeyEvent::kMod_AltKey;
                } else if (j_modifier == UlKeyEventModifiers::CTRL.get(env)) {
                    ul_event.modifiers |= ultralight::KeyEvent::kMod_CtrlKey;
                } else if (j_modifier == UlKeyEventModifiers::META.get(env)) {
                    ul_event.modifiers |= ultralight::KeyEvent::kMod_MetaKey;
                } else if (j_modifier == UlKeyEventModifiers::SHIFT.get(env)) {
                    ul_event.modifiers |= ultralight::KeyEvent::kMod_ShiftKey;
                } else {
                    throw std::runtime_error("Invalid key event modifier");
                }
            }
        }

        ul_event.virtual_key_code = UlKeyEvent::VIRTUAL_KEY_CODE.get(env, j_event);
        ul_event.native_key_code = UlKeyEvent::NATIVE_KEY_CODE.get(env, j_event);

        if (auto j_key_identifier = UlKeyEvent::KEY_IDENTIFIER.get(env, j_event); j_key_identifier.is_valid()) {
            ul_event.key_identifier = j_key_identifier.to_utf16();
        }

        if (auto j_text = UlKeyEvent::TEXT.get(env, j_event); j_text.is_valid()) {
            ul_event.text = j_text.to_utf16();
        }

        if (auto j_unmodified_text = UlKeyEvent::UNMODIFIED_TEXT.get(env, j_event); j_unmodified_text.is_valid()) {
            ul_event.unmodified_text = j_unmodified_text.to_utf16();
        }

        ul_event.is_keypad = UlKeyEvent::IS_KEYPAD.get(env, j_event);
        ul_event.is_auto_repeat = UlKeyEvent::IS_AUTO_REPEAT.get(env, j_event);
        ul_event.is_system_key = UlKeyEvent::IS_SYSTEM_KEY.get(env, j_event);

        view->FireKeyEvent(ul_event);
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeFireMouseEvent(JNIEnv *env, jobject self, jobject event) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;
        using ujr::native_access::UlMouseEvent;
        using ujr::native_access::UlMouseEventType;
        using ujr::native_access::UlMouseButton;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));

        auto j_event = env.wrap_argument(event);

        ultralight::MouseEvent ul_event {};

        auto j_type = UlMouseEvent::TYPE.get(env, j_event).require_non_null_argument("event.type");
        if (j_type == UlMouseEventType::MOVED.get(env)) {
            ul_event.type = ultralight::MouseEvent::kType_MouseMoved;
        } else if (j_type == UlMouseEventType::DOWN.get(env)) {
            ul_event.type = ultralight::MouseEvent::kType_MouseDown;
        } else if (j_type == UlMouseEventType::UP.get(env)) {
            ul_event.type = ultralight::MouseEvent::kType_MouseUp;
        } else {
            throw std::runtime_error("Invalid mouse event type");
        }

        ul_event.x = UlMouseEvent::X.get(env, j_event);
        ul_event.y = UlMouseEvent::Y.get(env, j_event);

        if (auto j_button = UlMouseEvent::BUTTON.get(env, j_event); j_button.is_valid()) {
            if (j_button == UlMouseButton::LEFT.get(env)) {
                ul_event.button = ultralight::MouseEvent::kButton_Left;
            } else if (j_button == UlMouseButton::MIDDLE.get(env)) {
                ul_event.button = ultralight::MouseEvent::kButton_Middle;
            } else if (j_button == UlMouseButton::RIGHT.get(env)) {
                ul_event.button = ultralight::MouseEvent::kButton_Right;
            } else if (j_button == UlMouseButton::NONE.get(env)) {
                ul_event.button = ultralight::MouseEvent::kButton_None;
            } else {
                throw std::runtime_error("Invalid mouse event button");
            }

        } else {
            ul_event.button = ultralight::MouseEvent::kButton_None;
        }

        view->FireMouseEvent(ul_event);
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeFireScrollEvent(JNIEnv *env, jobject self, jobject event) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;
        using ujr::native_access::UlScrollEvent;
        using ujr::native_access::UlScrollEventType;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));

        auto j_event = env.wrap_argument(event);

        ultralight::ScrollEvent ul_event {};

        auto j_type = UlScrollEvent::TYPE.get(env, j_event).require_non_null_argument("event.type");
        if (j_type == UlScrollEventType::BY_PIXEL.get(env)) {
            ul_event.type = ultralight::ScrollEvent::kType_ScrollByPixel;
        } else if (j_type == UlScrollEventType::BY_PAGE.get(env)) {
            ul_event.type = ultralight::ScrollEvent::kType_ScrollByPage;
        } else {
            throw std::runtime_error("Invalid scroll event type");
        }

        ul_event.delta_x = UlScrollEvent::DELTA_X.get(env, j_event);
        ul_event.delta_y = UlScrollEvent::DELTA_Y.get(env, j_event);

        view->FireScrollEvent(ul_event);
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeSetViewListener(JNIEnv *env, jobject self, jobject listener) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *collector = reinterpret_cast<ujr::ViewCollector *>(JNIUlView::NATIVE_COLLECTOR.get(env, self));

        auto j_listener = env.wrap_argument(listener);
        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));

        ultralight::ViewListener *new_native_listener = nullptr;

        if (j_listener.is_valid()) {
            new_native_listener = new ujr::ViewListener(j_listener.clone_as_global());
        }

        auto *old_listener = collector->view_listener;
        view->set_view_listener(new_native_listener);
        collector->view_listener = new_native_listener;
        delete old_listener;
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeViewListener(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) -> jobject {
        using ujr::native_access::JNIUlView;
        using ujr::native_access::JNIUlViewListenerNative;

        auto *collector = reinterpret_cast<ujr::ViewCollector *>(JNIUlView::NATIVE_COLLECTOR.get(env, self));
        if (collector->view_listener == nullptr) {
            // No listener set, return null
            return nullptr;
        }

        // Test if the listener is a JNI listener
        auto *jni_listener = dynamic_cast<ujr::ViewListener *>(collector->view_listener);
        if (jni_listener) {
            // It is, we can return the Java listener
            return jni_listener->get_j_listener().get();
        }

        // We have to construct a Java listener wrapper
        auto jni_listener_ref = JNIUlViewListenerNative::CLAZZ.alloc_object(env);
        JNIUlViewListenerNative::HANDLE.set(env, jni_listener_ref, reinterpret_cast<jlong>(collector->view_listener));

        return jni_listener_ref.leak();
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeSetLoadListener(JNIEnv *env, jobject self, jobject listener) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *collector = reinterpret_cast<ujr::ViewCollector *>(JNIUlView::NATIVE_COLLECTOR.get(env, self));

        auto j_listener = env.wrap_argument(listener);
        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));

        ultralight::LoadListener *new_native_listener = nullptr;

        if (j_listener.is_valid()) {
            new_native_listener = new ujr::LoadListener(j_listener.clone_as_global());
        }

        auto *old_listener = collector->load_listener;
        view->set_load_listener(new_native_listener);
        collector->load_listener = new_native_listener;
        delete old_listener;
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeLoadListener(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) -> jobject {
        using ujr::native_access::JNIUlView;
        using ujr::native_access::JNIUlLoadListenerNative;

        auto *collector = reinterpret_cast<ujr::ViewCollector *>(JNIUlView::NATIVE_COLLECTOR.get(env, self));
        if (collector->load_listener == nullptr) {
            // No listener set, return null
            return nullptr;
        }

        // Test if the listener is a JNI listener
        auto *jni_listener = dynamic_cast<ujr::LoadListener *>(collector->load_listener);
        if (jni_listener) {
            // It is, we can return the Java listener
            return jni_listener->get_j_listener().get();
        }

        // We have to construct a Java listener wrapper
        auto jni_listener_ref = JNIUlLoadListenerNative::CLAZZ.alloc_object(env);
        JNIUlLoadListenerNative::HANDLE.set(env, jni_listener_ref, reinterpret_cast<jlong>(collector->load_listener));

        return jni_listener_ref.leak();
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeSetNeedsPaint(JNIEnv *env, jobject self, jboolean needs_paint) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));
        view->set_needs_paint(needs_paint);
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeNeedsPaint(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));

        return view->needs_paint();
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlView_nativeCreateLocalInspectorView(JNIEnv *env, jobject self) {
    ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlView;

        auto *view = reinterpret_cast<ultralight::View *>(JNIUlView::HANDLE.get(env, self));

        view->CreateLocalInspectorView();
    });
}

namespace ujr {
    ViewCollector::ViewCollector(ultralight::View *view)
        : view(view)
        , view_listener(nullptr)
        , load_listener(nullptr) {}

    void ViewCollector::collect() {
        while (!dom_attachments.empty()) {
            auto env = JniEnv::from_thread();
            auto token = dom_attachments.back().token.clone_as_local(env);
            view->DetachDOMDataContext(dom_attachments.back().context);
            remove_dom_attachment(env, token.get());
        }
        if (view_listener && view->view_listener() == view_listener) view->set_view_listener(nullptr);
        if (load_listener && view->load_listener() == load_listener) view->set_load_listener(nullptr);
        if (editor_listener && view->editor_listener() == editor_listener.get()) view->set_editor_listener(nullptr);
        if (download_listener && view->download_listener() == download_listener.get()) view->set_download_listener(nullptr);
        if (network_listener && view->network_listener() == network_listener.get()) view->set_network_listener(nullptr);
        download_listener.reset(); network_listener.reset();
        editor_listener.reset();
        delete view_listener;
        delete load_listener;
        view->Release();
    }
} // namespace ujr
