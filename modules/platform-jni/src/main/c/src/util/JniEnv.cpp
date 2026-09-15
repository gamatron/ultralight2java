#include "ujr/util/JniEnv.hpp"

#include <stdexcept>
#include <utility>

namespace ujr {
    std::atomic<JavaVM *> JniEnv::jvm = nullptr;

    namespace {
        /** SDK workers do not keep the JVM alive and detach when their native thread exits. */
        struct WorkerAttachment {
            JavaVM *vm = nullptr;
            ~WorkerAttachment() {
                if (vm && JniEnv::from_thread(false).is_valid()) vm->DetachCurrentThread();
            }
        };
        thread_local WorkerAttachment worker_attachment;
    }

    JniEnv::JniEnv(JNIEnv *env)
        : env(env) {}

    JniEnv::JniEnv(const JniEnv &other)
        : env(other.env) {}

    JniEnv::JniEnv(JniEnv &&other) noexcept
        : env(other.env) {
        other.env = nullptr;
    }

    JniEnv &JniEnv::operator=(const JniEnv &other) {
        if (&other != this) {
            this->env = other.env;
        }

        return *this;
    }

    JniEnv &JniEnv::operator=(JniEnv &&other) noexcept {
        this->env = other.env;
        other.env = nullptr;

        return *this;
    }

    void JniEnv::init(JavaVM *o_jvm) { JniEnv::jvm = o_jvm; }

    void JniEnv::deinit() { JniEnv::jvm = nullptr; }

    JniEnv JniEnv::from_existing(JNIEnv *env) { return JniEnv(env); }

    JniEnv JniEnv::from_thread(bool auto_attach) {
        JNIEnv *env = nullptr;
        auto *vm = jvm.load();
        if (!vm) return JniEnv(nullptr);

        auto result = vm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_8);
        if (result == JNI_EDETACHED) {
            if (auto_attach) {
                // Automatically attach the thread to the JVM
                result = vm->AttachCurrentThreadAsDaemon(reinterpret_cast<void **>(&env), nullptr);

                if (result != JNI_OK) {
                    // JVM is probably shutting down, return an invalid environment
                    return JniEnv(nullptr);
                }
                worker_attachment.vm = vm;
            } else {
                // Not attached and not allowed to attach, return an invalid environment
                return JniEnv(nullptr);
            }
        }

        // GetEnv can also fail for an unsupported JNI version.
        return JniEnv(result == JNI_OK ? env : nullptr);
    }

    JniEnv JniEnv::require_existing_from_thread() {
        auto env = from_thread(false);

        if (!env.is_valid()) {
            throw std::runtime_error("Thread not attached to JVM");
        }

        return env;
    }

    bool JniEnv::is_valid() const { return env != nullptr; }

    JNIEnv *JniEnv::get() const { return env; }

    JNIEnv *JniEnv::operator->() const { return get(); }
} // namespace ujr