#pragma once

#include "ujr/support/GC.hpp"

#include <JavaScriptCore/JSContextRef.h>

namespace ujr {
    // SDK 2 beta.2 Linux freezes JSC options at first standalone VM creation.
    void note_standalone_javascript();
    void validate_renderer_javascript_order(const JniEnv &env);
    void note_renderer_created();
    class JSContext {
    public:
        explicit JSContext() = delete;

        static JniLocalRef<jobject> wrap(const JniEnv &env, JSContextRef context);
    };
}
