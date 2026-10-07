#include "ujr/wrapper/clipboard/Clipboard.hpp"
#include "ujr/ClipboardData.hpp"
#include "ujr/util/JniCallbackGuard.hpp"
#include "net_gamatron_ujr_platform_jni_wrapper_clipboard_JNIUlClipboard_native_access.hpp"

namespace ujr {
    Clipboard::Clipboard(JniGlobalRef<jobject> j_clipboard)
        : j_clipboard(std::move(j_clipboard)) {}

    void Clipboard::Clear() {
        using native_access::JNIUlClipboard;

        jni_callback_guard([&](auto env) { JNIUlClipboard::CLEAR.invoke(env, j_clipboard); });
    }

    ultralight::RefPtr<ultralight::ClipboardData> Clipboard::Read() {
        using native_access::JNIUlClipboard;

        return jni_callback_guard([&](auto env) {
            auto j_result = JNIUlClipboard::READ.invoke(env, j_clipboard);
            return clipboard_from_java(env, j_result.get());
        });
    }

    void Clipboard::Write(ultralight::RefPtr<ultralight::ClipboardData> data) {
        using native_access::JNIUlClipboard;

        jni_callback_guard([&](auto env) {
            auto payload = clipboard_to_java(env, data);
            JNIUlClipboard::WRITE.invoke(env, j_clipboard, payload);
        });
    }

    const JniGlobalRef<jobject> &Clipboard::get_j_clipboard() const { return j_clipboard; }
} // namespace ujr
