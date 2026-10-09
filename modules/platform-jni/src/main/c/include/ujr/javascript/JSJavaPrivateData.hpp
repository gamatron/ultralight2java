#pragma once

#include <memory>
#include <string>
#include <unordered_map>

#include <JavaScriptCore/JSObjectRef.h>

#include "ujr/util/JniRef.hpp"

namespace ujr {
    struct JSClassJavaSharedData;
    std::shared_ptr<const JSClassJavaSharedData> shared_data_for_class(JSClassRef clazz);
    void register_shared_data(JSClassRef clazz, std::shared_ptr<const JSClassJavaSharedData> data);
    void unregister_shared_data(JSClassRef clazz);
    void clear_shared_class_data();
    struct JSStaticMethodData {
        JSClassRef clazz;
        std::string name;
    };
    void register_static_method(JSObjectRef function, JSClassRef clazz, const std::string &name);
    const JSStaticMethodData *static_method_data(JSObjectRef function);
    void register_class_static_methods(JSContextRef context, JSObjectRef object, std::shared_ptr<const JSClassJavaSharedData> data);

    class JSClassCreationScope {
    private:
        std::shared_ptr<const JSClassJavaSharedData> previous;
    public:
        explicit JSClassCreationScope(std::shared_ptr<const JSClassJavaSharedData> data);
        ~JSClassCreationScope();
        JSClassCreationScope(const JSClassCreationScope &) = delete;
        JSClassCreationScope &operator=(const JSClassCreationScope &) = delete;
    };

    std::shared_ptr<const JSClassJavaSharedData> pending_class_data();

    /**
     * Callbacks for a JavaScript property.
     */
    struct JSClassJavaProperty {
        JniGlobalRef<jobject> get_property;
        JniGlobalRef<jobject> set_property;
    };

    /**
     * Callbacks and lookup data for a JavaScript class.
     */
    struct JSClassJavaSharedData {
        explicit JSClassJavaSharedData();

        /**
         * Map of property names to property callbacks.
         */
        std::unordered_map<std::string, JSClassJavaProperty> static_property_callbacks;

        /**
         * Map of function names to function callbacks.
         */
        std::unordered_map<std::string, JniGlobalRef<jobject>> static_function_callbacks;

        std::shared_ptr<const JSClassJavaSharedData> parent;
        JSClassRef clazz = nullptr;
        JSClassAttributes attributes = kJSClassAttributeNone;

        JniGlobalRef<jobject> initialize_callback;
        JniGlobalRef<jobject> finalize_callback;
        JniGlobalRef<jobject> has_property_callback;
        JniGlobalRef<jobject> get_property_callback;
        JniGlobalRef<jobject> set_property_callback;
        JniGlobalRef<jobject> delete_property_callback;
        JniGlobalRef<jobject> get_property_names_callback;
        JniGlobalRef<jobject> call_as_function_callback;
        JniGlobalRef<jobject> call_as_constructor_callback;
        JniGlobalRef<jobject> has_instance_callback;
        JniGlobalRef<jobject> convert_to_type_callback;
    };

    class JSJavaPrivateData {
    private:
        std::shared_ptr<const JSClassJavaSharedData> shared_data;
        JniGlobalRef<jobject> java_private_data;

    public:
        explicit JSJavaPrivateData(
            std::shared_ptr<const JSClassJavaSharedData> shared_data,
            const JniEnv &env,
            const JniStrongRef<jobject> &java_private_data
        );

        ~JSJavaPrivateData();

        /**
         * Retrieves the shared data for the class.
         *
         * @return the shared data
         */
        [[nodiscard]] const std::shared_ptr<const JSClassJavaSharedData> &get_shared_data() const;

        /**
         * Retrieves the java private data.
         *
         * @return the java private data
         */
        [[nodiscard]] const JniGlobalRef<jobject> &get_java_private_data() const;
    };
} // namespace ujr
