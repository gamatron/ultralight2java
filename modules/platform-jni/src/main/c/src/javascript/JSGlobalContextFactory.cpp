#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSClass_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContextGroup_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSGlobalContextFactory.h"

#include "ujr/javascript/JSGlobalContext.hpp"
#include "ujr/javascript/JSContext.hpp"
#include "ujr/javascript/JSJavaPrivateData.hpp"
#include "ujr/util/JniEntryGuard.hpp"

#include <stdexcept>

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSGlobalContextFactory_nativeCreate(
    JNIEnv *env, jobject, jobject global_class
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSClass;

        auto j_global_class = env.wrap_argument(global_class);

        JSClassRef js_global_class = nullptr;
        if (j_global_class.is_valid()) {
            js_global_class = reinterpret_cast<JSClassRef>(JNIJSCJSClass::HANDLE.get(env, global_class));
        }

        auto shared_data = js_global_class ? ujr::shared_data_for_class(js_global_class) : nullptr;
        ujr::JSClassCreationScope creation_scope(shared_data);
        ujr::note_standalone_javascript();
        // JSGlobalContextCreate can select a process-wide compatibility VM on
        // macOS when JavaScriptCore is supplied by WebCore rather than Apple's
        // framework. A standalone context must own a fresh group so releasing
        // its last reference runs finalizers before runtime metadata is freed.
        auto context = JSGlobalContextCreateInGroup(nullptr, js_global_class);
        if (!context) throw std::runtime_error("Global JavaScript context could not be created");
        try {
            if (js_global_class) {
                auto global_object = JSContextGetGlobalObject(context);
                if (!JSObjectGetPrivate(global_object)) {
                    JSObjectSetPrivate(
                        global_object,
                        new ujr::JSJavaPrivateData(shared_data, env, ujr::JniLocalRef<jobject>::null(env))
                    );
                }
                ujr::register_class_static_methods(context, global_object, shared_data);
            }
        } catch (...) {
            JSGlobalContextRelease(context);
            throw;
        }

        return ujr::JSGlobalContext::wrap(env, context).leak();
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSGlobalContextFactory_nativeCreateInGroup(
    JNIEnv *env, jobject, jobject group, jobject global_class
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSClass;
        using ujr::native_access::JNIJSCJSContextGroup;

        auto j_global_class = env.wrap_argument(global_class);

        JSClassRef js_global_class = nullptr;
        if (j_global_class.is_valid()) {
            js_global_class = reinterpret_cast<JSClassRef>(JNIJSCJSClass::HANDLE.get(env, global_class));
        }

        auto js_group = reinterpret_cast<JSContextGroupRef>(JNIJSCJSContextGroup::HANDLE.get(env, group));
        auto shared_data = js_global_class ? ujr::shared_data_for_class(js_global_class) : nullptr;
        ujr::JSClassCreationScope creation_scope(shared_data);
        ujr::note_standalone_javascript();
        auto context = JSGlobalContextCreateInGroup(js_group, js_global_class);
        if (!context) throw std::runtime_error("Global JavaScript context could not be created");
        try {
            if (js_global_class) {
                auto global_object = JSContextGetGlobalObject(context);
                if (!JSObjectGetPrivate(global_object)) {
                    JSObjectSetPrivate(
                        global_object,
                        new ujr::JSJavaPrivateData(shared_data, env, ujr::JniLocalRef<jobject>::null(env))
                    );
                }
                ujr::register_class_static_methods(context, global_object, shared_data);
            }
        } catch (...) {
            JSGlobalContextRelease(context);
            throw;
        }

        return ujr::JSGlobalContext::wrap(env, context).leak();
    });
}
