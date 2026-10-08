#include "ujr/wrapper/buffer/BufferNative.hpp"
#include "ujr/Bitmap.hpp"
#include "net_gamatron_ujr_api_bitmap_UlBitmapFormat_native_access.hpp"
#include "net_gamatron_ujr_api_math_IntRect_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlBitmap.h"
#include "net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_native_access.hpp"

#include <Ultralight/String.h>

#include <memory>
#include <stdexcept>

#include "ujr/util/JniEntryGuard.hpp"

JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeWidth(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        return bitmap->width();
    });
}

JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeHeight(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        return bitmap->height();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeBounds(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;
        using ujr::native_access::IntRect;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        auto bounds = bitmap->bounds();

        auto j_bounds = IntRect::CLAZZ.alloc_object(env);
        IntRect::LEFT.set(env, j_bounds, bounds.left);
        IntRect::TOP.set(env, j_bounds, bounds.top);
        IntRect::RIGHT.set(env, j_bounds, bounds.right);
        IntRect::BOTTOM.set(env, j_bounds, bounds.bottom);

        return j_bounds.leak();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeFormat(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) -> jobject {
        using ujr::native_access::JNIUlBitmap;
        using ujr::native_access::UlBitmapFormat;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        auto format = bitmap->format();

        switch (format) {
            case ultralight::BitmapFormat::A8_UNORM:
                return UlBitmapFormat::A8_UNORM.get(env).leak();
            case ultralight::BitmapFormat::BGRA8_UNORM_SRGB:
                return UlBitmapFormat::BGRA8_UNORM_SRGB.get(env).leak();
            case ultralight::BitmapFormat::RG8_UNORM: return UlBitmapFormat::RG8_UNORM.get(env).leak();
            case ultralight::BitmapFormat::BC1_UNORM: return UlBitmapFormat::BC1_UNORM.get(env).leak();
            case ultralight::BitmapFormat::BC2_UNORM: return UlBitmapFormat::BC2_UNORM.get(env).leak();
            case ultralight::BitmapFormat::BC3_UNORM: return UlBitmapFormat::BC3_UNORM.get(env).leak();
            case ultralight::BitmapFormat::BC7_UNORM: return UlBitmapFormat::BC7_UNORM.get(env).leak();
            case ultralight::BitmapFormat::RGBA16F: return UlBitmapFormat::RGBA16F.get(env).leak();
            case ultralight::BitmapFormat::RGBA16UI: return UlBitmapFormat::RGBA16UI.get(env).leak();
            case ultralight::BitmapFormat::RGBA32F: return UlBitmapFormat::RGBA32F.get(env).leak();
            default:
                throw std::runtime_error("Unknown bitmap format");
        }
    });
}

JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeBpp(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        return bitmap->bpp();
    });
}

JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeRowBytes(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        return bitmap->row_bytes();
    });
}

JNIEXPORT jlong JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeSize(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        return bitmap->size();
    });
}

JNIEXPORT jboolean JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeOwnsPixels(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        return bitmap->owns_pixels();
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeLockPixels(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;

        auto *ul_surface = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        auto *pixels = ul_surface->LockPixels();

        auto direct_buffer = env->NewDirectByteBuffer(pixels, ul_surface->size());
        if (direct_buffer || env->ExceptionCheck()) {
            return direct_buffer;
        }

        // Direct buffers not supported, use a byte array
        auto indirect_array
            = ujr::JniLocalRef<jbyteArray>::wrap(env, env->NewByteArray(static_cast<jsize>(ul_surface->size())));
        if (!indirect_array.is_valid() || env->ExceptionCheck()) {
            return static_cast<jobject>(indirect_array.leak());
        }

        // Copy the data from the pixel buffer to the array and store the original pointer
        env->SetByteArrayRegion(
            indirect_array.get(),
            0,
            static_cast<jsize>(ul_surface->size()),
            reinterpret_cast<jbyte *>(pixels)
        );
        JNIUlBitmap::LOCKED_PIXELS.set(env, self, reinterpret_cast<jlong>(pixels));

        return static_cast<jobject>(indirect_array.leak());
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeUnlockPixels(JNIEnv* raw,jobject self,jbyteArray storage) {
    ujr::jni_entry_guard(raw,[&](auto env) {
        using ujr::native_access::JNIUlBitmap;
        auto* bitmap = reinterpret_cast<ultralight::Bitmap*>(JNIUlBitmap::HANDLE.get(env,self));
        if (storage) {
            auto length = env->GetArrayLength(storage);
            auto* pixels = reinterpret_cast<jbyte*>(JNIUlBitmap::LOCKED_PIXELS.get(env,self));
            if (!pixels || static_cast<size_t>(length) != bitmap->size()) throw std::invalid_argument("Invalid bitmap pixel writeback");
            env->GetByteArrayRegion(storage,0,length,pixels); ujr::JniException::throw_if_pending(env);
        }
        bitmap->UnlockPixels(); JNIUlBitmap::LOCKED_PIXELS.set(env,self,static_cast<jlong>(0));
    },false);
}

JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeIsEmpty(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        return bitmap->IsEmpty();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeErase(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        bitmap->Erase();
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeSet(JNIEnv *env, jobject self, jobject other) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;
        using ujr::native_access::JNIUlBitmap;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        auto *other_bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, other));

        ultralight::RefPtr<ultralight::Bitmap> other_bitmap_ref(other_bitmap);
        bitmap->Set(other_bitmap_ref);
    });
}

JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeDrawBitmap(
    JNIEnv *env, jobject self, jobject src_rect, jobject dest_rect, jobject bitmap, jboolean pad_repeat
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;
        using ujr::native_access::IntRect;

        auto j_src_rect = env.wrap_argument(src_rect);
        auto j_dest_rect = env.wrap_argument(dest_rect);
        auto *self_bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        auto *other_bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, bitmap));

        ultralight::IntRect ul_src_rect { IntRect::LEFT.get(env, j_src_rect),
                                          IntRect::TOP.get(env, j_src_rect),
                                          IntRect::RIGHT.get(env, j_src_rect),
                                          IntRect::BOTTOM.get(env, j_src_rect) };

        ultralight::IntRect ul_dest_rect { IntRect::LEFT.get(env, j_dest_rect),
                                           IntRect::TOP.get(env, j_dest_rect),
                                           IntRect::RIGHT.get(env, j_dest_rect),
                                           IntRect::BOTTOM.get(env, j_dest_rect) };

        return self_bitmap->DrawBitmap(ul_src_rect, ul_dest_rect, other_bitmap, pad_repeat);
    });
}

JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeWritePNG(
    JNIEnv *env, jobject self, jstring path, jboolean convert_to_rgba, jboolean convert_to_straight_alpha
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        auto j_path = env.wrap_argument(path);

        auto path8 = j_path.to_utf8();
        return bitmap->WritePNG(path8.c_str(), convert_to_rgba, convert_to_straight_alpha);
    });
}

JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeResample(
    JNIEnv *env, jobject self, jobject destination, jboolean high_quality
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;
        using ujr::native_access::JNIUlBitmap;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        auto *other_bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, destination));

        ultralight::RefPtr<ultralight::Bitmap> other_bitmap_ref(other_bitmap);
        return bitmap->Resample(other_bitmap_ref, high_quality);
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeSwapRedBlueChannels(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        bitmap->SwapRedBlueChannels();
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeConvertToStraightAlpha(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        bitmap->ConvertToStraightAlpha();
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeConvertToPremultipliedAlpha(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIUlBitmap;

        auto *bitmap = reinterpret_cast<ultralight::Bitmap *>(JNIUlBitmap::HANDLE.get(env, self));
        bitmap->ConvertToPremultipliedAlpha();
    });
}

namespace ujr {
    JniLocalRef<jobject> Bitmap::wrap(const JniEnv &env, ultralight::RefPtr<ultralight::Bitmap> bitmap) {
        using ujr::native_access::JNIUlBitmap;

        if (!bitmap) throw std::runtime_error("SDK bitmap allocation failed");
        auto j_bitmap = JNIUlBitmap::CLAZZ.alloc_object(env);
        auto *bitmap_ref = bitmap.LeakRef();
        try {
            JNIUlBitmap::HANDLE.set(env, j_bitmap, reinterpret_cast<jlong>(bitmap_ref));
            JNIUlBitmap::IDENTITY.set(env, j_bitmap, reinterpret_cast<jlong>(bitmap_ref));
            auto collector = std::make_unique<ujr::BitmapCollector>(bitmap_ref);
            JNIUlBitmap::COLLECTOR.set(env, j_bitmap, reinterpret_cast<jlong>(collector.get()));
            ujr::GCSupport::attach_collector(env, j_bitmap, collector.get());
            collector.release();
            return j_bitmap;
        } catch (...) {
            bitmap_ref->Release();
            throw;
        }
    }

    BitmapCollector::BitmapCollector(ultralight::Bitmap *bitmap)
        : bitmap(bitmap) {}

    void BitmapCollector::collect() { bitmap->Release(); } // namespace ujr
} // namespace ujr

JNIEXPORT jboolean JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeIsCompressed(JNIEnv* raw,jobject self) {
    return ujr::jni_entry_guard(raw,[&](auto env) {
        auto* bitmap=reinterpret_cast<ultralight::Bitmap*>(ujr::native_access::JNIUlBitmap::HANDLE.get(env,self));
        return static_cast<jboolean>(bitmap->is_compressed());
    });
}
JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUlBitmap_nativeEncodePNG(JNIEnv* raw,jobject self,jboolean rgba,jboolean straight) {
    return ujr::jni_entry_guard(raw,[&](auto env) -> jobject {
        auto* bitmap=reinterpret_cast<ultralight::Bitmap*>(ujr::native_access::JNIUlBitmap::HANDLE.get(env,self));
        auto buffer=bitmap->EncodePNG(rgba,straight);
        return buffer ? ujr::BufferNative::as_java_buffer(env,buffer).leak() : nullptr;
    });
}
