#include <Ultralight/platform/FontLoader.h>
#include "ujr/Platform.hpp"
#include "ujr/util/JniEntryGuard.hpp"
#include "ujr/wrapper/buffer/BufferNative.hpp"
#include "net_gamatron_ujr_platform_jni_font_JNIUlFontFile.h"
#include "net_gamatron_ujr_platform_jni_font_JNIUlFontFile_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlPlatform.h"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_native_access.hpp"
#include <vector>
#include <memory>
namespace {
using Access = ujr::native_access::JNIUlFontFile;
class FontSourceAccess {
    ujr::JniGlobalRef<jclass> type;
    jmethodID path, bytes, face;
public:
    explicit FontSourceAccess(ujr::JniEnv env) : type(ujr::JniGlobalRef<jclass>::wrap(nullptr)) {
        auto local = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/api/font/UltralightFontSource"));
        ujr::JniException::throw_if_pending(env); type = local.clone_as_global();
        path = env->GetMethodID(type.get(), "filePath", "()Ljava/lang/String;"); ujr::JniException::throw_if_pending(env);
        bytes = env->GetMethodID(type.get(), "bytes", "()[B"); ujr::JniException::throw_if_pending(env);
        face = env->GetMethodID(type.get(), "faceIndex", "()I"); ujr::JniException::throw_if_pending(env);
    }
    ultralight::RefPtr<ultralight::FontFile> create(ujr::JniEnv env, jobject source) const {
        if (!source) return nullptr;
        jint index = env->CallIntMethod(source, face); ujr::JniException::throw_if_pending(env);
        if (index < -1) throw std::invalid_argument("Invalid font face index");
        auto data = ujr::JniLocalRef<jbyteArray>::wrap(env, static_cast<jbyteArray>(env->CallObjectMethod(source, bytes)));
        ujr::JniException::throw_if_pending(env);
        if (data) {
            auto size = env->GetArrayLength(data.get());
            std::vector<jbyte> copied(static_cast<size_t>(size));
            if (size) { env->GetByteArrayRegion(data.get(), 0, size, copied.data()); }
            ujr::JniException::throw_if_pending(env);
            auto buffer = ultralight::Buffer::CreateFromCopy(copied.data(),copied.size());
            if (!buffer) throw std::runtime_error("SDK failed to allocate font buffer");
            return ultralight::FontFile::Create(buffer,index);
        }
        auto name = ujr::JniLocalRef<jstring>::wrap(env, static_cast<jstring>(env->CallObjectMethod(source,path)));
        ujr::JniException::throw_if_pending(env);
        return ultralight::FontFile::Create(ultralight::String(name.require_non_null_argument("font path").to_utf16()), index);
    }
};
class FontCollector final : public ujr::NativeCollector {
    ultralight::RefPtr<ultralight::FontFile> file;
public:
    explicit FontCollector(ultralight::RefPtr<ultralight::FontFile> file) : file(file) {}
    void collect() override { file = nullptr; }
};
jobject wrap(ujr::JniEnv env, ultralight::RefPtr<ultralight::FontFile> file) {
    if (!file) throw std::runtime_error("SDK failed to allocate FontFile");
    auto value = Access::CLAZZ.alloc_object(env);
    auto collector = std::make_unique<FontCollector>(file);
    Access::HANDLE.set(env,value,reinterpret_cast<jlong>(file.get()));
    Access::COLLECTOR.set(env,value,reinterpret_cast<jlong>(collector.get()));
    ujr::GCSupport::attach_collector(env,value,collector.get()); collector.release(); return value.leak();
}
ultralight::FontFile* file(ujr::JniEnv env,jobject self) {
    auto* result = reinterpret_cast<ultralight::FontFile*>(Access::HANDLE.get(env,self));
    if (!result) throw std::invalid_argument("Closed FontFile");
    return result;
}
class FontLoader final : public ultralight::FontLoader {
    ujr::JniGlobalRef<jobject> delegate;
    FontSourceAccess source;
    jmethodID fallback, characters, load;
public:
    FontLoader(ujr::JniEnv env,ujr::JniGlobalRef<jobject> delegate) : delegate(std::move(delegate)), source(env) {
        auto type = ujr::JniLocalRef<jclass>::wrap(env, env->GetObjectClass(this->delegate.get()));
        fallback = env->GetMethodID(type.get(),"fallbackFont","()Ljava/lang/String;"); ujr::JniException::throw_if_pending(env);
        characters = env->GetMethodID(type.get(),"fallbackFontForCharacters","(Ljava/lang/String;IZ)Ljava/lang/String;"); ujr::JniException::throw_if_pending(env);
        load = env->GetMethodID(type.get(),"load","(Ljava/lang/String;IZ)Lnet/gamatron/ujr/api/font/UltralightFontSource;"); ujr::JniException::throw_if_pending(env);
    }
    ultralight::String fallback_font() const override {
        return ujr::jni_callback_guard([&](auto env) -> ultralight::String {
            auto value = ujr::JniLocalRef<jstring>::wrap(env, static_cast<jstring>(env->CallObjectMethod(delegate.get(),fallback)));
            ujr::JniException::throw_if_pending(env); return value.require_non_null_argument("fallback font").to_utf16();
        });
    }
    ultralight::String fallback_font_for_characters(const ultralight::String& text,int weight,bool italic) const override {
        return ujr::jni_callback_guard([&](auto env) -> ultralight::String {
            auto input = ujr::JniLocalRef<jstring>::from_utf16(env,text.utf16());
            auto value = ujr::JniLocalRef<jstring>::wrap(env, static_cast<jstring>(env->CallObjectMethod(delegate.get(),characters,input.get(),static_cast<jint>(weight),static_cast<jboolean>(italic))));
            ujr::JniException::throw_if_pending(env); return value.require_non_null_argument("fallback font for characters").to_utf16();
        });
    }
    ultralight::RefPtr<ultralight::FontFile> Load(const ultralight::String& family,int weight,bool italic) override {
        return ujr::jni_callback_guard([&](auto env) {
            auto input = ujr::JniLocalRef<jstring>::from_utf16(env,family.utf16());
            auto value = ujr::JniLocalRef<jobject>::wrap(env, env->CallObjectMethod(delegate.get(),load,input.get(),static_cast<jint>(weight),static_cast<jboolean>(italic)));
            ujr::JniException::throw_if_pending(env); return source.create(env,value.get());
        });
    }
};
}
JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_font_JNIUlFontFile_nativeCreate(JNIEnv* raw,jclass,jobject value) {
    return ujr::jni_entry_guard(raw,[&](auto env) { return wrap(env,FontSourceAccess(env).create(env,value)); });
}
JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_font_JNIUlFontFile_nativeIsInMemory(JNIEnv* raw,jobject self) {
    return ujr::jni_entry_guard(raw,[&](auto env) { return static_cast<jboolean>(file(env,self)->is_in_memory()); });
}
JNIEXPORT jstring JNICALL Java_net_gamatron_ujr_platform_jni_font_JNIUlFontFile_nativeFilePath(JNIEnv* raw,jobject self) {
    return ujr::jni_entry_guard(raw,[&](auto env) { return ujr::JniLocalRef<jstring>::from_utf16(env,file(env,self)->filepath().utf16()).leak(); });
}
JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_font_JNIUlFontFile_nativeBuffer(JNIEnv* raw,jobject self) {
    return ujr::jni_entry_guard(raw,[&](auto env) -> jobject { auto value=file(env,self)->buffer(); return value ? ujr::BufferNative::as_java_buffer(env,value).leak() : nullptr; });
}
JNIEXPORT jint JNICALL Java_net_gamatron_ujr_platform_jni_font_JNIUlFontFile_nativeFaceIndex(JNIEnv* raw,jobject self) {
    return ujr::jni_entry_guard(raw,[&](auto env) { return static_cast<jint>(file(env,self)->face_index()); });
}
JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_font_JNIUlFontFile_nativeHash(JNIEnv* raw,jobject self) {
    return ujr::jni_entry_guard(raw,[&](auto env) { return static_cast<jlong>(file(env,self)->hash()); });
}
JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeSetFontLoader(JNIEnv* raw,jobject self,jobject value) {
    ujr::jni_entry_guard(raw,[&](auto env) {
        auto* collector = reinterpret_cast<ujr::PlatformCollector*>(ujr::native_access::JNIUlPlatform::NATIVE_COLLECTOR.get(env,self));
        if (collector->renderer_created) throw std::invalid_argument("Install the font loader before creating the renderer");
        auto next = value ? std::make_shared<FontLoader>(env,env.wrap_argument(value).clone_as_global()) : nullptr;
        auto* platform = reinterpret_cast<ultralight::Platform*>(ujr::native_access::JNIUlPlatform::HANDLE.get(env,self));
        platform->set_font_loader(next.get()); collector->font_loader = std::move(next);
    });
}
