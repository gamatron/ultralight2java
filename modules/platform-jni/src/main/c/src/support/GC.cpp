#include "ujr/support/GC.hpp"
#include "net_gamatron_ujr_platform_jni_gc_ObjectCollector.h"
#include "net_gamatron_ujr_platform_jni_gc_ObjectCollector_native_access.hpp"

#include "ujr/util/JniEntryGuard.hpp"
#include "ujr/Platform.hpp"
#include "ujr/Renderer.hpp"
#include "ujr/javascript/JSJavaPrivateData.hpp"
#include <algorithm>
#include <vector>

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_gc_ObjectCollector_nativeCollect(
    JNIEnv *env, jclass /* self */, jlongArray collectors, jboolean release_class_data
) {
    ujr::jni_entry_guard(env, [&](auto env) {
        // The contract of collectors states that it is never null, has at least one element
        // and that the last element is a 0.
        //
        // We can't use critical access here as collectors may interact with JNI
        jlong *collectors_ptr = env->GetLongArrayElements(collectors, nullptr);

        if (!collectors_ptr) return;
        std::vector<ujr::NativeCollector *> pending;
        for (size_t i = 0; collectors_ptr[i] != 0; i++) {
            pending.push_back(reinterpret_cast<ujr::NativeCollector *>(collectors_ptr[i]));
        }
        auto priority = [](ujr::NativeCollector *item) {
            if (dynamic_cast<ujr::PlatformCollector *>(item)) return 2;
            if (dynamic_cast<ujr::RendererCollector *>(item)) return 1;
            return 0;
        };
        std::stable_sort(pending.begin(), pending.end(), [&](auto a, auto b) { return priority(a) < priority(b); });
        for (auto collector : pending) {

            try {
                collector->collect();
                delete collector;
            } catch (...) {
                // Collectors are never allowed to throw exceptions
                //
                // TODO: Deal with this better
                std::abort();
            }
        }

        env->ReleaseLongArrayElements(collectors, collectors_ptr, JNI_ABORT);
        if (release_class_data) ujr::clear_shared_class_data();
    });
}

namespace ujr {
    NativeCollector::NativeCollector() = default;

    NativeCollector::~NativeCollector() = default;

    void GCSupport::attach_collector(const JniEnv &env, const JniStrongRef<jobject> &obj, NativeCollector *collector) {
        using native_access::ObjectCollector;

        ObjectCollector::ATTACH_COLLECTOR.invoke(env, obj.get(), reinterpret_cast<jlong>(collector));
    }
} // namespace ujr
