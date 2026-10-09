#include <jni.h>
#include <Ultralight/Defines.h>
#if defined(_WIN32) && (ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1)
#include <Windows.h>
#include <vector>
#include <cstdio>
namespace {
    bool compatible_msvc_runtime() {
        HMODULE runtime = GetModuleHandleW(L"msvcp140.dll");
        if (!runtime) return false;
        wchar_t path[32768];
        if (!GetModuleFileNameW(runtime, path, 32768)) return false;
        DWORD unused = 0;
        DWORD size = GetFileVersionInfoSizeW(path, &unused);
        std::vector<unsigned char> info(size);
        if (!size || !GetFileVersionInfoW(path, 0, size, info.data())) return false;
        VS_FIXEDFILEINFO *version = nullptr;
        UINT length = 0;
        if (!VerQueryValueW(info.data(), L"\\", reinterpret_cast<void **>(&version), &length)) return false;
        return HIWORD(version->dwFileVersionMS) > 14 ||
               (HIWORD(version->dwFileVersionMS) == 14 && LOWORD(version->dwFileVersionMS) >= 40);
    }
}
#endif

#include "ujr/util/JniEnv.hpp"
#include "ujr/util/JniException.hpp"

extern "C" [[maybe_unused]] jint JNI_OnLoad(JavaVM *vm, void *) {
#if defined(_WIN32) && (ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1)
    if (!compatible_msvc_runtime()) {
        std::fputs("Ultralight SDK 2 requires Microsoft C++ runtime 14.40 or newer. "
                   "This JVM loaded an older msvcp140.dll. Use a current JDK (tested: JDK 25); "
                   "updating only the system redistributable may not replace the JDK's bundled DLL.\n", stderr);
        return JNI_ERR;
    }
#endif
    ujr::JniEnv::init(vm);
    if (!ujr::JniException::initialize(ujr::JniEnv::from_thread(false))) {
        ujr::JniEnv::deinit();
        return JNI_ERR;
    }

    // Unload will not be called when the version is not supported, which
    // means that JniEnv::jvm will not be cleared. However, this is fine
    // since the library will be unloaded anyway and thus never have the
    // chance to create a JniEnv.
    return JNI_VERSION_1_8;
}

extern "C" [[maybe_unused]] void JNI_OnUnload(JavaVM *, void *) {
    ujr::JniException::shutdown();
    ujr::JniEnv::deinit();
}
