#include "ujr/javascript/JSContextGroup.hpp"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContextGroup_native_access.hpp"

#include <memory>

namespace ujr {
    JniLocalRef<jobject> JSContextGroup::wrap(const JniEnv &env, JSContextGroupRef group) {
        using native_access::JNIJSCJSContextGroup;

        try {
            auto j_group = JNIJSCJSContextGroup::CLAZZ.alloc_object(env);
            JNIJSCJSContextGroup::HANDLE.set(env, j_group, reinterpret_cast<jlong>(group));
            JNIJSCJSContextGroup::IDENTITY.set(env, j_group, reinterpret_cast<jlong>(group));
            auto collector = std::make_unique<JSContextGroupCollector>(group);
            JNIJSCJSContextGroup::COLLECTOR.set(env, j_group, reinterpret_cast<jlong>(collector.get()));
            ujr::GCSupport::attach_collector(env, j_group, collector.get());
            collector.release();
            return j_group;
        } catch (...) {
            JSContextGroupRelease(group);
            throw;
        }
    }

    JSContextGroupCollector::JSContextGroupCollector(JSContextGroupRef group)
        : group(group) {}

    void JSContextGroupCollector::collect() { JSContextGroupRelease(group); }
} // namespace ujr
