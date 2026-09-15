#pragma once

#include <Ultralight/View.h>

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

    public:
        ultralight::ViewListener *view_listener;
        ultralight::LoadListener *load_listener;

        explicit ViewCollector(ultralight::View *view);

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
