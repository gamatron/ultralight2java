#pragma once
#include <Ultralight/Listener.h>
#include <Ultralight/View.h>
#include <memory>
#include "ujr/DOMValues.hpp"
#include "ujr/util/JniCallbackGuard.hpp"

namespace ujr {
class EditorListener final : public ultralight::EditorListener, public std::enable_shared_from_this<EditorListener> {
    JniGlobalRef<jobject> listener;
    void dispatch(ultralight::View* caller, const char* method, const ultralight::EditableState* state = nullptr) {
        auto alive = shared_from_this();
        auto view = ultralight::RefPtr(caller);
        jni_callback_guard([&](auto env) {
            auto type = JniLocalRef<jclass>::wrap(env, env->GetObjectClass(listener.get())); JniException::throw_if_pending(env);
            if (state) {
                auto bounds = JniLocalRef<jobject>::wrap(env, dom_value(env, "net/gamatron/ujr/api/math/FloatRect", "(FFFF)V", state->bounds.left, state->bounds.top, state->bounds.right, state->bounds.bottom));
                auto copied = JniLocalRef<jobject>::wrap(env, dom_value(env, "net/gamatron/ujr/api/editor/EditableState", "(IZZIILnet/gamatron/ujr/api/math/FloatRect;)V",
                    static_cast<jint>(state->type), static_cast<jboolean>(state->is_mutable), static_cast<jboolean>(state->view_has_focus),
                    static_cast<jint>(state->input_mode), static_cast<jint>(state->enter_key_hint), bounds.get()));
                auto invoke = env->GetMethodID(type.get(), method, "(Lnet/gamatron/ujr/api/editor/EditableState;)V"); JniException::throw_if_pending(env);
                env->CallVoidMethod(listener.get(), invoke, copied.get()); JniException::throw_if_pending(env);
            } else {
                auto invoke = env->GetMethodID(type.get(), method, "()V"); JniException::throw_if_pending(env);
                env->CallVoidMethod(listener.get(), invoke); JniException::throw_if_pending(env);
            }
        });
    }
public:
    explicit EditorListener(JniGlobalRef<jobject> listener) : listener(std::move(listener)) {}
    void OnChangeEditableState(ultralight::View* caller, const ultralight::EditableState& state) override { dispatch(caller, "onChangeEditableState", &state); }
    void OnUpdateComposition(ultralight::View* caller) override { dispatch(caller, "onUpdateComposition"); }
    void OnDiscardComposition(ultralight::View* caller) override { dispatch(caller, "onDiscardComposition"); }
};
}
