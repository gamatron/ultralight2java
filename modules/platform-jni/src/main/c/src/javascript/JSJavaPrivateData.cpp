#include "ujr/javascript/JSJavaPrivateData.hpp"

#include <unordered_map>

namespace ujr {
    namespace {
        thread_local std::shared_ptr<const JSClassJavaSharedData> pending_data;

        std::unordered_map<JSClassRef, std::shared_ptr<const JSClassJavaSharedData>> &class_data() {
            static std::unordered_map<JSClassRef, std::shared_ptr<const JSClassJavaSharedData>> data;
            return data;
        }
    }

    std::shared_ptr<const JSClassJavaSharedData> shared_data_for_class(JSClassRef clazz) {
        auto it = class_data().find(clazz);
        return it == class_data().end() ? std::shared_ptr<const JSClassJavaSharedData>() : it->second;
    }

    void register_shared_data(JSClassRef clazz, std::shared_ptr<const JSClassJavaSharedData> data) {
        class_data()[clazz] = std::move(data);
    }

    void unregister_shared_data(JSClassRef clazz) { class_data().erase(clazz); }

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
