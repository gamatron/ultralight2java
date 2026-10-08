#pragma once
#include <Ultralight/Listener.h>
#include <Ultralight/NetworkRequest.h>
#include <Ultralight/Buffer.h>
#include <Ultralight/View.h>
#include <memory>
#include <stdexcept>
#include "ujr/util/JniCallbackGuard.hpp"
#include "ujr/util/JniRef.hpp"

namespace ujr {
class JavaTransferListener {
protected:
    JniGlobalRef<jobject> listener;
    explicit JavaTransferListener(JniGlobalRef<jobject> listener) : listener(std::move(listener)) {}
    jmethodID method(JniEnv env, const char* name, const char* signature) {
        auto type = JniLocalRef<jclass>::wrap(env, env->GetObjectClass(listener.get())); JniException::throw_if_pending(env);
        auto result = env->GetMethodID(type.get(), name, signature); JniException::throw_if_pending(env); return result;
    }
    template<typename... Args> void invoke(JniEnv env, const char* name, const char* signature, Args... args) {
        auto target = method(env, name, signature); env->CallVoidMethod(listener.get(), target, args...); JniException::throw_if_pending(env);
    }
};
class DownloadListener final : public ultralight::DownloadListener, private JavaTransferListener, public std::enable_shared_from_this<DownloadListener> {
    bool id_failed = false;
public:
    explicit DownloadListener(JniGlobalRef<jobject> listener) : JavaTransferListener(std::move(listener)) {}
    ultralight::DownloadId NextDownloadId(ultralight::View* caller) override {
        auto alive = shared_from_this(); auto view = ultralight::RefPtr(caller); id_failed = true;
        return jni_callback_guard([&](auto env) -> ultralight::DownloadId {
            auto result = env->CallLongMethod(listener.get(), method(env, "nextDownloadId", "()J")); JniException::throw_if_pending(env);
            if (result < 0 || static_cast<uint64_t>(result) > UINT32_MAX) throw std::invalid_argument("Invalid download id");
            id_failed = false; return static_cast<ultralight::DownloadId>(result);
        });
    }
    bool OnRequestDownload(ultralight::View* caller, ultralight::DownloadId id, const ultralight::String& url) override {
        auto alive = shared_from_this(); auto view = ultralight::RefPtr(caller);
        if (id_failed) return false;
        return jni_callback_guard([&](auto env) {
            auto text = JniLocalRef<jstring>::from_utf16(env, url.utf16());
            auto result = env->CallBooleanMethod(listener.get(), method(env, "onRequestDownload", "(JLjava/lang/String;)Z"), static_cast<jlong>(id), text.get()); JniException::throw_if_pending(env); return result == JNI_TRUE;
        });
    }
    void OnBeginDownload(ultralight::View* caller, ultralight::DownloadId id, const ultralight::String& url,
                         const ultralight::String& filename, int64_t length) override {
        auto alive = shared_from_this(); auto view = ultralight::RefPtr(caller);
        jni_callback_guard([&](auto env) {
            auto address = JniLocalRef<jstring>::from_utf16(env, url.utf16()); auto name = JniLocalRef<jstring>::from_utf16(env, filename.utf16());
            invoke(env, "onBeginDownload", "(JLjava/lang/String;Ljava/lang/String;J)V", static_cast<jlong>(id), address.get(), name.get(), static_cast<jlong>(length));
        });
    }
    void OnReceiveDataForDownload(ultralight::View* caller, ultralight::DownloadId id, ultralight::RefPtr<ultralight::Buffer> data) override {
        auto alive = shared_from_this(); auto view = ultralight::RefPtr(caller);
        jni_callback_guard([&](auto env) {
            auto size = data ? data->size() : 0;
            if (size > static_cast<size_t>(INT32_MAX)) throw std::length_error("Download chunk exceeds Java array capacity");
            auto copied = JniLocalRef<jbyteArray>::wrap(env, env->NewByteArray(static_cast<jsize>(size))); JniException::throw_if_pending(env);
            if (size) { env->SetByteArrayRegion(copied.get(), 0, static_cast<jsize>(size), static_cast<const jbyte*>(data->data())); } JniException::throw_if_pending(env);
            invoke(env, "onReceiveDataForDownload", "(J[B)V", static_cast<jlong>(id), copied.get());
        });
    }
    void OnFinishDownload(ultralight::View* caller, ultralight::DownloadId id) override {
        auto alive = shared_from_this(); auto view = ultralight::RefPtr(caller);
        jni_callback_guard([&](auto env) { invoke(env, "onFinishDownload", "(J)V", static_cast<jlong>(id)); });
    }
    void OnFailDownload(ultralight::View* caller, ultralight::DownloadId id) override {
        auto alive = shared_from_this(); auto view = ultralight::RefPtr(caller);
        jni_callback_guard([&](auto env) { invoke(env, "onFailDownload", "(J)V", static_cast<jlong>(id)); });
    }
};
class NetworkListener final : public ultralight::NetworkListener, private JavaTransferListener, public std::enable_shared_from_this<NetworkListener> {
public:
    explicit NetworkListener(JniGlobalRef<jobject> listener) : JavaTransferListener(std::move(listener)) {}
    bool OnNetworkRequest(ultralight::View* caller, ultralight::NetworkRequest& request) override {
        auto alive = shared_from_this(); auto view = ultralight::RefPtr(caller);
        return jni_callback_guard([&](auto env) {
            auto url = JniLocalRef<jstring>::from_utf16(env, request.url().utf16()); auto host = JniLocalRef<jstring>::from_utf16(env, request.urlHost().utf16());
            auto protocol = JniLocalRef<jstring>::from_utf16(env, request.urlProtocol().utf16()); auto verb = JniLocalRef<jstring>::from_utf16(env, request.httpMethod().utf16());
            auto origin = JniLocalRef<jstring>::from_utf16(env, request.httpOrigin().utf16()); auto agent = JniLocalRef<jstring>::from_utf16(env, request.httpUserAgent().utf16());
            auto decision = JniLocalRef<jobject>::wrap(env, env->CallObjectMethod(listener.get(), method(env, "onNetworkRequest",
                "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Lnet/gamatron/ujr/platform/jni/wrapper/listener/JNIUlNetworkListener$Decision;"), url.get(), host.get(), protocol.get(), verb.get(), origin.get(), agent.get())); JniException::throw_if_pending(env);
            auto type = JniLocalRef<jclass>::wrap(env, env->GetObjectClass(decision.get())); JniException::throw_if_pending(env);
            auto allow_method = env->GetMethodID(type.get(), "allow", "()Z"); JniException::throw_if_pending(env);
            auto pin_method = env->GetMethodID(type.get(), "pinnedPublicKey", "()Ljava/lang/String;"); JniException::throw_if_pending(env);
            auto allow = env->CallBooleanMethod(decision.get(), allow_method); JniException::throw_if_pending(env);
            auto pin = JniLocalRef<jstring>::wrap(env, static_cast<jstring>(env->CallObjectMethod(decision.get(), pin_method))); JniException::throw_if_pending(env);
            if (pin) request.EnforcePinnedPublicKey(ultralight::String(pin.to_utf16()));
            return allow == JNI_TRUE;
        });
    }
};
}
