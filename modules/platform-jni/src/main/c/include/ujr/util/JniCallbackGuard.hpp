#pragma once

#include <exception>
#include <mutex>
#include <stdexcept>
#include <type_traits>
#include <utility>
#include "ujr/util/JniEnv.hpp"

namespace ujr {
    /** Transfer the first SDK callback failure to the next completed Java-to-native call. */
    class CallbackFailure {
        inline static std::mutex mutex;
        inline static std::exception_ptr failure;
    public:
        static void capture() {
            std::lock_guard lock(mutex);
            if (!failure) failure = std::current_exception();
        }
        static void rethrow() {
            std::exception_ptr pending;
            {
                std::lock_guard lock(mutex);
                pending = std::exchange(failure, nullptr);
            }
            if (pending) std::rethrow_exception(pending);
        }
    };

    /** SDK resource callbacks can arrive on native workers and must not unwind into the SDK. */
    template<typename Cb>
    auto jni_callback_guard(Cb &&cb) -> std::invoke_result_t<Cb, JniEnv> {
        using Result = std::invoke_result_t<Cb, JniEnv>;
        try {
            auto env = JniEnv::from_thread();
            if (!env.is_valid()) throw std::runtime_error("Unable to attach SDK callback thread to JVM");
            return cb(env);
        } catch (...) {
            CallbackFailure::capture();
            if constexpr (!std::is_void_v<Result>) return Result{};
        }
    }
}
