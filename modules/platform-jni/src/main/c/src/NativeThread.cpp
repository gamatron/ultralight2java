#include "ujr/wrapper/thread/NativeThread.hpp"
#include <Ultralight/platform/Thread.h>
#include <atomic>
#include <memory>
#include <stdexcept>
#include <string>
#include <type_traits>
#include <cerrno>
#include <system_error>
#ifdef _WIN32
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <Windows.h>
#include <process.h>
#else
#include <pthread.h>
#endif
namespace ujr {
struct NativeThreadPayload {
    ultralight::ThreadEntryPoint entry;
    void* data;
    std::string name;
    void run() {
        try {
            if (!name.empty()) {
#ifdef _WIN32
                if (name.size() <= INT_MAX) {
                    int size = MultiByteToWideChar(CP_UTF8, MB_ERR_INVALID_CHARS, name.data(), static_cast<int>(name.size()), nullptr, 0);
                    if (size > 0) {
                        std::wstring text(static_cast<size_t>(size), L'\0');
                        MultiByteToWideChar(CP_UTF8, MB_ERR_INVALID_CHARS, name.data(), static_cast<int>(name.size()), text.data(), size);
                        SetThreadDescription(GetCurrentThread(), text.c_str());
                    }
                }
#else
#ifdef __APPLE__
                size_t limit = 63;
#else
                size_t limit = 15;
#endif
                if (limit > name.size()) limit = name.size();
                while (limit && limit < name.size() && (static_cast<unsigned char>(name[limit]) & 0xC0) == 0x80) --limit;
                auto text = name.substr(0, limit);
#ifdef __APPLE__
                pthread_setname_np(text.c_str());
#else
                pthread_setname_np(pthread_self(), text.c_str());
#endif
#endif
            }
        } catch (...) { /* Thread naming is optional; still execute the SDK entry point. */ }
        entry(data);
    }
};
#ifdef _WIN32
inline unsigned __stdcall native_thread_entry(void* data) { std::unique_ptr<NativeThreadPayload> payload(static_cast<NativeThreadPayload*>(data)); payload->run(); return 0; }
#else
inline void* native_thread_entry(void* data) { std::unique_ptr<NativeThreadPayload> payload(static_cast<NativeThreadPayload*>(data)); payload->run(); return nullptr; }
template<typename T> uint64_t pthread_handle(T value) {
    if constexpr (std::is_pointer_v<T>) return static_cast<uint64_t>(reinterpret_cast<uintptr_t>(value));
    else return static_cast<uint64_t>(value);
}
inline std::atomic<uint64_t> next_native_thread_id{1};
#endif
void NativeThreadRequest::start(std::string name) {
        if (started) throw std::invalid_argument("Thread request already started");
        if (!entry) throw std::invalid_argument("Null SDK thread entry point");
        auto payload = std::make_unique<NativeThreadPayload>(NativeThreadPayload{entry, data, std::move(name)});
#ifdef _WIN32
        unsigned id = 0;
        auto* transferred = payload.release();
        uintptr_t handle = _beginthreadex(nullptr, 0, native_thread_entry, transferred, 0, &id);
        if (!handle) { delete transferred; throw std::system_error(errno, std::generic_category(), "Native SDK thread creation failed"); }
        result = {static_cast<uint32_t>(id), static_cast<uint64_t>(handle)};
#else
        uint64_t id = next_native_thread_id.fetch_add(1);
        if (!id || id > UINT32_MAX) throw std::overflow_error("SDK thread IDs exhausted");
        pthread_t thread;
        auto* transferred = payload.release();
        int error = pthread_create(&thread, nullptr, native_thread_entry, transferred);
        if (error) { delete transferred; throw std::system_error(error, std::generic_category(), "Native SDK thread creation failed"); }
        result = {static_cast<uint32_t>(id), pthread_handle(thread)};
#endif
        started = true;
    }
}
