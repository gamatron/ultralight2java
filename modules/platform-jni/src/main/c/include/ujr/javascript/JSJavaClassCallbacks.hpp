#pragma once

#include <JavaScriptCore/JSObjectRef.h>
#include <Ultralight/Defines.h>

namespace ujr {
    /**
     * Utility bridge class for JavaScript Java callbacks.
     */
    class JSJavaClassCallbacks {
    public:
        explicit JSJavaClassCallbacks() = delete;

        static JSValueRef get_static_property(
            JSContextRef ctx,
#if ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1
            JSClassRef js_class,
#endif
            JSObjectRef object, JSStringRef property_name, JSValueRef *exception
        );

        static bool set_static_property(
            JSContextRef ctx,
#if ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1
            JSClassRef js_class,
#endif
            JSObjectRef object,
            JSStringRef property_name,
            JSValueRef value,
            JSValueRef *exception
        );

        static void initialize(JSContextRef ctx,
#if ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1
                               JSClassRef js_class,
#endif
                               JSObjectRef object);

#if ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1
        static void finalize(JSClassRef js_class, JSObjectRef object);
#else
        static void finalize(JSObjectRef object);
#endif

        static bool has_property(JSContextRef ctx,
#if ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1
                                 JSClassRef js_class,
#endif
                                 JSObjectRef object, JSStringRef property_name);

        static JSValueRef get_property(
            JSContextRef ctx,
#if ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1
            JSClassRef js_class,
#endif
            JSObjectRef object, JSStringRef property_name, JSValueRef *exception
        );

        static bool set_property(
            JSContextRef ctx,
#if ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1
            JSClassRef js_class,
#endif
            JSObjectRef object,
            JSStringRef property_name,
            JSValueRef value,
            JSValueRef *exception
        );

        static bool delete_property(
            JSContextRef ctx,
#if ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1
            JSClassRef js_class,
#endif
            JSObjectRef object, JSStringRef property_name, JSValueRef *exception
        );

        static void get_property_names(
            JSContextRef ctx,
#if ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1
            JSClassRef js_class,
#endif
            JSObjectRef object, JSPropertyNameAccumulatorRef property_names
        );

        // SDK 2 beta 2 invokes automatic-prototype static functions using this ABI.
        static JSValueRef call_static_function_legacy(
            JSContextRef ctx, JSObjectRef function, JSObjectRef this_object,
            size_t argument_count, const JSValueRef arguments[], JSValueRef *exception
        );

        static JSValueRef call_as_function(
            JSContextRef ctx,
#if ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1
            JSClassRef js_class,
#endif
#if ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1
            JSStringRef class_name,
#endif
            JSObjectRef function,
            JSObjectRef this_object,
            size_t argument_count,
            const JSValueRef arguments[],
            JSValueRef *exception
        );

        static JSObjectRef call_as_constructor(
            JSContextRef ctx,
#if ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1
            JSClassRef js_class,
#endif
            JSObjectRef constructor,
            size_t argument_count,
            const JSValueRef arguments[],
            JSValueRef *exception
        );

        static bool has_instance(
            JSContextRef ctx,
#if ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1
            JSClassRef js_class,
#endif
            JSObjectRef constructor,
            JSValueRef possible_instance,
            JSValueRef *exception
        );

        static JSValueRef convert_to_type(
            JSContextRef ctx,
#if ULTRALIGHT_VERSION_MAJOR >= 2 || ULTRALIGHT_VERSION_PATCH >= 1
            JSClassRef js_class,
#endif
            JSObjectRef object,
            JSType type,
            JSValueRef *exception
        );
    };
} // namespace ujr
