#pragma once

#include <Ultralight/View.h>
#include <Ultralight/CAPI/CAPI_DOMData.h>
#include <vector>
#include <memory>

#include "ujr/support/GC.hpp"

namespace ujr {
    class View {
    public:
        explicit View() = delete;

        static JniLocalRef<jobject> wrap(const JniEnv &env, ultralight::RefPtr<ultralight::View> view);
    };

    class ViewCollector : public NativeCollector {
    private:
        ultralight::View *view;
        struct DomAttachment { ULDOMDataContext context; JniGlobalRef<jobject> token; };
        std::vector<DomAttachment> dom_attachments;

    public:
        ultralight::ViewListener *view_listener;
        ultralight::LoadListener *load_listener;
        std::shared_ptr<ultralight::EditorListener> editor_listener;
        std::shared_ptr<ultralight::DownloadListener> download_listener;
        std::shared_ptr<ultralight::NetworkListener> network_listener;

        explicit ViewCollector(ultralight::View *view);
        bool track_dom_attachment(JniEnv env, ULDOMDataContext context, jobject token);
        void remove_dom_attachment(const JniEnv& env, jobject token);

        void collect() final;
    };

    class LockedJSContextCollector : public NativeCollector {
    private:
        ultralight::RefPtr<ultralight::JSContext> context;

    public:
        explicit LockedJSContextCollector(ultralight::RefPtr<ultralight::JSContext> context);

        void collect() final;
    };
} // namespace ujr
