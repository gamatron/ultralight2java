#include "ujr/javascript/JSJavaPrivateData.hpp"

#include <unordered_map>
#include <Ultralight/Defines.h>
#include <JavaScriptCore/JSStringRef.h>

namespace ujr {
    namespace {
        thread_local std::shared_ptr<const JSClassJavaSharedData> pending_data;
        thread_local std::unordered_map<JSObjectRef, JSStaticMethodData> static_methods;

        std::unordered_map<JSClassRef, std::shared_ptr<const JSClassJavaSharedData>> &class_data() {
            static thread_local std::unordered_map<JSClassRef, std::shared_ptr<const JSClassJavaSharedData>> data;
            return data;
        }
    }

    std::shared_ptr<const JSClassJavaSharedData> shared_data_for_class(JSClassRef clazz) {
        auto it = class_data().find(clazz);
        return it == class_data().end() ? std::shared_ptr<const JSClassJavaSharedData>() : it->second;
    }

    void register_shared_data(JSClassRef clazz, std::shared_ptr<const JSClassJavaSharedData> data) {
        auto inserted = class_data().emplace(clazz, std::move(data));
#if ULTRALIGHT_VERSION_MAJOR >= 2
        if (inserted.second) JSClassRetain(clazz);
#endif
    }

    void unregister_shared_data(JSClassRef clazz) {
#if ULTRALIGHT_VERSION_MAJOR < 2
        class_data().erase(clazz);
#else
        (void)clazz;
        // SDK classes/static methods can outlive their Java class wrapper. Keep
        // metadata in the owner runtime arena until all SDK groups are destroyed.
#endif
    }

    void register_static_method(JSObjectRef function, JSClassRef clazz, const std::string &name) {
        static_methods.insert_or_assign(function, JSStaticMethodData { clazz, name });
    }

    const JSStaticMethodData *static_method_data(JSObjectRef function) {
        auto it = static_methods.find(function);
        return it == static_methods.end() ? nullptr : &it->second;
    }

    void register_class_static_methods(JSContextRef context, JSObjectRef object, std::shared_ptr<const JSClassJavaSharedData> data) {
        // JSObjectMake installs the automatic prototype AFTER initializeEx.
        // Use the SDK's own functions and keep no JS values or contexts alive.
        JSValueRef prototype = JSObjectGetPrototype(context, object);
        while (data) {
            if (!(data->attributes & kJSClassAttributeNoAutomaticPrototype)) {
                if (!prototype || !JSValueIsObject(context, prototype)) break;
                auto target = JSValueToObject(context, prototype, nullptr);
                for (const auto &entry : data->static_function_callbacks) {
                    auto name = JSStringCreateWithUTF8CString(entry.first.c_str());
                    JSValueRef error = nullptr;
                    auto value = JSObjectGetProperty(context, target, name, &error);
                    JSStringRelease(name);
                    if (!error && value && JSValueIsObject(context, value)) {
                        auto function = JSValueToObject(context, value, nullptr);
                        if (JSObjectIsFunction(context, function)) register_static_method(function, data->clazz, entry.first);
                    }
                }
                prototype = JSObjectGetPrototype(context, target);
            }
            data = data->parent;
        }
    }

    void clear_shared_class_data() {
        static_methods.clear();
#if ULTRALIGHT_VERSION_MAJOR >= 2
        for (const auto &entry : class_data()) JSClassRelease(entry.first);
#endif
        class_data().clear();
    }

    JSClassCreationScope::JSClassCreationScope(std::shared_ptr<const JSClassJavaSharedData> data)
        : previous(std::move(pending_data)) {
        pending_data = std::move(data);
    }

    JSClassCreationScope::~JSClassCreationScope() { pending_data = std::move(previous); }

    std::shared_ptr<const JSClassJavaSharedData> pending_class_data() { return pending_data; }

    JSJavaPrivateData::JSJavaPrivateData(
        std::shared_ptr<const JSClassJavaSharedData> shared_data,
        const JniEnv &env,
        const JniStrongRef<jobject> &java_private_data
    )
        : shared_data(std::move(shared_data))
        , java_private_data(java_private_data.clone_as_global(env)) {
    }

    JSJavaPrivateData::~JSJavaPrivateData() = default;

    const std::shared_ptr<const JSClassJavaSharedData> &JSJavaPrivateData::get_shared_data() const {
        return shared_data;
    }

    const JniGlobalRef<jobject> &JSJavaPrivateData::get_java_private_data() const { return java_private_data; }

    JSClassJavaSharedData::JSClassJavaSharedData()
        : static_property_callbacks()
        , static_function_callbacks()
        , parent()
        , initialize_callback(JniGlobalRef<jobject>::null())
        , finalize_callback(JniGlobalRef<jobject>::null())
        , has_property_callback(JniGlobalRef<jobject>::null())
        , get_property_callback(JniGlobalRef<jobject>::null())
        , set_property_callback(JniGlobalRef<jobject>::null())
        , delete_property_callback(JniGlobalRef<jobject>::null())
        , get_property_names_callback(JniGlobalRef<jobject>::null())
        , call_as_function_callback(JniGlobalRef<jobject>::null())
        , call_as_constructor_callback(JniGlobalRef<jobject>::null())
        , has_instance_callback(JniGlobalRef<jobject>::null())
        , convert_to_type_callback(JniGlobalRef<jobject>::null()) {}
} // namespace ujr
