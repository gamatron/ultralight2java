#include "ujr/javascript/JSClass.hpp"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSClass_native_access.hpp"
#include "ujr/javascript/JSJavaPrivateData.hpp"

#include <memory>

namespace ujr {
    JniLocalRef<jobject> JSClass::wrap(const JniEnv &env, JSClassRef clazz) {
        using native_access::JNIJSCJSClass;

        try {
            auto j_class = JNIJSCJSClass::CLAZZ.alloc_object(env);
            JNIJSCJSClass::HANDLE.set(env, j_class, reinterpret_cast<jlong>(clazz));
            JNIJSCJSClass::IDENTITY.set(env, j_class, reinterpret_cast<jlong>(clazz));
            auto collector = std::make_unique<JSClassCollector>(clazz);
            JNIJSCJSClass::COLLECTOR.set(env, j_class, reinterpret_cast<jlong>(collector.get()));
            GCSupport::attach_collector(env, j_class, collector.get());
            collector.release();
            return j_class;
        } catch (...) {
            unregister_shared_data(clazz);
            JSClassRelease(clazz);
            throw;
        }
    }

    JSClassCollector::JSClassCollector(JSClassRef clazz)
        : clazz(clazz) {}

    void JSClassCollector::collect() {
        unregister_shared_data(clazz);
        JSClassRelease(clazz);
    }
} // namespace ujr
