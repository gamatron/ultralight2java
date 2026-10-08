#include <Ultralight/ImageSource.h>
#include "ujr/Bitmap.hpp"
#include "ujr/Platform.hpp"
#include "ujr/util/JniEntryGuard.hpp"
#include "net_gamatron_ujr_platform_jni_image_JNIUlImageSource.h"
#include "net_gamatron_ujr_platform_jni_image_JNIUlImageSource_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlPlatform.h"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_native_access.hpp"
#include <memory>
#include <stdexcept>

namespace {
using Access = ujr::native_access::JNIUlImageSource;
class ImageCollector final : public ujr::NativeCollector {
    ultralight::RefPtr<ultralight::ImageSource> source;
public:
    explicit ImageCollector(ultralight::RefPtr<ultralight::ImageSource> value) : source(value) {}
    void collect() override { source = nullptr; }
};
ultralight::ImageSource* image(ujr::JniEnv env,jobject self) {
    auto* value = reinterpret_cast<ultralight::ImageSource*>(Access::HANDLE.get(env,self));
    if (!value) throw std::invalid_argument("Closed image source");
    return value;
}
ultralight::RefPtr<ultralight::Bitmap> bitmap(ujr::JniEnv env,jobject value) {
    if (!value) return nullptr;
    auto* result = reinterpret_cast<ultralight::Bitmap*>(ujr::native_access::JNIUlBitmap::HANDLE.get(env,value));
    if (!result) throw std::invalid_argument("Closed bitmap");
    return ultralight::RefPtr<ultralight::Bitmap>(result);
}
jobject wrap(ujr::JniEnv env,ultralight::RefPtr<ultralight::ImageSource> source) {
    if (!source) return nullptr;
    auto value = Access::CLAZZ.alloc_object(env);
    auto collector = std::make_unique<ImageCollector>(source);
    Access::HANDLE.set(env,value,reinterpret_cast<jlong>(source.get()));
    Access::COLLECTOR.set(env,value,reinterpret_cast<jlong>(collector.get()));
    ujr::GCSupport::attach_collector(env,value,collector.get()); collector.release();
    return value.leak();
}
ujr::PlatformCollector* platformCollector(ujr::JniEnv env,jobject self) {
    return reinterpret_cast<ujr::PlatformCollector*>(ujr::native_access::JNIUlPlatform::NATIVE_COLLECTOR.get(env,self));
}
std::string identifier(ujr::JniEnv env,jstring id) {
    auto text = ultralight::String(env.wrap_argument(id).require_non_null_argument("id").to_utf16()).utf8();
    return std::string(text.data(),text.length());
}
}
JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_image_JNIUlImageSource_nativeCreateBitmap(JNIEnv* raw,jclass,jobject value) {
    return ujr::jni_entry_guard(raw,[&](auto env) { return wrap(env,ultralight::ImageSource::CreateFromBitmap(bitmap(env,value))); });
}
JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_image_JNIUlImageSource_nativeCreateTexture(JNIEnv* raw,jclass,jlong width,jlong height,jlong textureId,jfloat left,jfloat top,jfloat right,jfloat bottom,jobject value) {
    return ujr::jni_entry_guard(raw,[&](auto env) {
        ultralight::Rect uv {left,top,right,bottom};
        return wrap(env,ultralight::ImageSource::CreateFromTexture(static_cast<uint32_t>(width),static_cast<uint32_t>(height),static_cast<uint32_t>(textureId),uv,bitmap(env,value)));
    });
}
JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_image_JNIUlImageSource_nativeWidth(JNIEnv* raw,jobject self) {
    return ujr::jni_entry_guard(raw,[&](auto env) { return static_cast<jlong>(image(env,self)->width()); });
}
JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_image_JNIUlImageSource_nativeHeight(JNIEnv* raw,jobject self) {
    return ujr::jni_entry_guard(raw,[&](auto env) { return static_cast<jlong>(image(env,self)->height()); });
}
JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_image_JNIUlImageSource_nativeTextureId(JNIEnv* raw,jobject self) {
    return ujr::jni_entry_guard(raw,[&](auto env) { return static_cast<jlong>(image(env,self)->texture_id()); });
}
JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_image_JNIUlImageSource_nativeTextureUV(JNIEnv* raw,jobject self) {
    return ujr::jni_entry_guard(raw,[&](auto env) {
        auto uv = image(env,self)->texture_uv();
        auto type = ujr::JniLocalRef<jclass>::wrap(env,env->FindClass("net/gamatron/ujr/api/math/FloatRect")); ujr::JniException::throw_if_pending(env);
        auto ctor = env->GetMethodID(type.get(),"<init>","(FFFF)V"); ujr::JniException::throw_if_pending(env);
        auto result = env->NewObject(type.get(),ctor,uv.left,uv.top,uv.right,uv.bottom); ujr::JniException::throw_if_pending(env);
        return result;
    });
}
JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_image_JNIUlImageSource_nativeBitmap(JNIEnv* raw,jobject self) {
    return ujr::jni_entry_guard(raw,[&](auto env) -> jobject {
        auto value = image(env,self)->bitmap(); return value ? ujr::Bitmap::wrap(env,value).leak() : nullptr;
    });
}
JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_image_JNIUlImageSource_nativeInvalidate(JNIEnv* raw,jobject self) {
    ujr::jni_entry_guard(raw,[&](auto env) { image(env,self)->Invalidate(); });
}
JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeAddImageSource(JNIEnv* raw,jobject self,jstring id,jobject value) {
    ujr::jni_entry_guard(raw,[&](auto env) {
        auto text = identifier(env,id);
        // Track before mutation so an allocation failure cannot leave an untracked registration.
        platformCollector(env,self)->image_source_ids.insert(text);
        ultralight::ImageSourceProvider::instance().AddImageSource(ultralight::String(text.data(),text.size()),ultralight::RefPtr<ultralight::ImageSource>(image(env,value)));
    });
}
JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeRemoveImageSource(JNIEnv* raw,jobject self,jstring id) {
    ujr::jni_entry_guard(raw,[&](auto env) {
        auto text = identifier(env,id);
        ultralight::ImageSourceProvider::instance().RemoveImageSource(ultralight::String(text.data(),text.size()));
        platformCollector(env,self)->image_source_ids.erase(text);
    });
}
JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlPlatform_nativeGetImageSource(JNIEnv* raw,jobject self,jstring id) {
    return ujr::jni_entry_guard(raw,[&](auto env) {
        return wrap(env,ultralight::ImageSourceProvider::instance().GetImageSource(ultralight::String(env.wrap_argument(id).require_non_null_argument("id").to_utf16())));
    });
}
