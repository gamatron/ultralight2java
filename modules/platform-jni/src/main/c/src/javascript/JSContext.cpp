#include "ujr/javascript/JSContext.hpp"
#include "net_gamatron_ujr_platform_jni_impl_javascript_callbacks_JNIJSCFunctionCallback_native_access.hpp"
#include "ujr/javascript/JSJavaPrivateData.hpp"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSClass_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext.h"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSObject_native_access.hpp"
#include "net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSValue_native_access.hpp"

#include <atomic>
#include <vector>
#include <memory>

#include "ujr/javascript/JniJavaScriptValueException.hpp"
#include "ujr/javascript/JSContextGroup.hpp"
#include "ujr/javascript/JSGlobalContext.hpp"
#include "ujr/javascript/JSObject.hpp"
#include "ujr/javascript/JSString.hpp"
#include "ujr/javascript/JSUtil.hpp"
#include "ujr/javascript/JSBulk.hpp"
#include "ujr/javascript/JSValue.hpp"
#include "ujr/util/JniEntryGuard.hpp"


namespace ujr {
#ifdef __linux__
    namespace {
        std::atomic<bool> renderer_started { false };
        std::atomic<bool> standalone_started_first { false };
    }
#endif
    void note_standalone_javascript() {
#ifdef __linux__
        if (!renderer_started.load()) standalone_started_first.store(true);
#endif
    }
    void validate_renderer_javascript_order(const JniEnv &env) {
#ifdef __linux__
        if (!renderer_started.load() && standalone_started_first.load()) {
            auto type = JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/IllegalStateException"));
            JniException::throw_if_pending(env);
            env->ThrowNew(type.get(), "SDK 2.0.0-beta.2 Linux requires creating the renderer before standalone JavaScript contexts or groups in this process");
            JniException::throw_if_pending(env);
        }
#else
        (void)env;
#endif
    }
    void note_renderer_created() {
#ifdef __linux__
        renderer_started.store(true);
#endif
    }
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeGetGlobalContext(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        auto global_context = JSContextGetGlobalContext(context);

        JSGlobalContextRetain(global_context);
        return ujr::JSGlobalContext::wrap(env, global_context).leak();
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeGetGroup(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        auto group = JSContextGetGroup(context);

        JSContextGroupRetain(group);
        return ujr::JSContextGroup::wrap(env, group).leak();
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeGetGlobalObject(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        auto global_object = JSContextGetGlobalObject(context);

        return ujr::JSObject::wrap(env, context, global_object).leak();
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeUndefined(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        auto value = JSValueMakeUndefined(context);

        return ujr::JSValue::wrap(env, context, value).leak();
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeNull(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        auto value = JSValueMakeNull(context);

        return ujr::JSValue::wrap(env, context, value).leak();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeBoolean(
    JNIEnv *env, jobject self, jboolean value
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        auto js_value = JSValueMakeBoolean(context, value);

        return ujr::JSValue::wrap(env, context, js_value).leak();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeNumber(
    JNIEnv *env, jobject self, jdouble value
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        auto js_value = JSValueMakeNumber(context, value);

        return ujr::JSValue::wrap(env, context, js_value).leak();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeString(
    JNIEnv *env, jobject self, jstring value
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto j_value = env.wrap_argument(value);
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));

        auto js_string = ujr::JSString::from_java(env, j_value);
        auto js_value = JSValueMakeString(context, js_string);
        JSStringRelease(js_string);

        return ujr::JSValue::wrap(env, context, js_value).leak();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeSymbol(
    JNIEnv *env, jobject self, jstring description
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto j_description = env.wrap_argument(description);
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));

        auto js_string = ujr::JSString::from_java(env, j_description);
        auto js_value = JSValueMakeSymbol(context, js_string);
        JSStringRelease(js_string);

        return ujr::JSValue::wrap(env, context, js_value).leak();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeFromJSONString(
    JNIEnv *env, jobject self, jstring json_value
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto j_json_value = env.wrap_argument(json_value);
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));

        auto js_string = ujr::JSString::from_java(env, j_json_value);
        auto js_value = JSValueMakeFromJSONString(context, js_string);
        JSStringRelease(js_string);

        return ujr::JSValue::wrap(env, context, js_value).leak();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeObject(
    JNIEnv *env, jobject self, jobject clazz
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;
        using ujr::native_access::JNIJSCJSObject;
        using ujr::native_access::JNIJSCJSClass;

        auto j_clazz = env.wrap_argument(clazz);
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));

        JSClassRef js_class = nullptr;
        if (j_clazz.is_valid()) {
            js_class = reinterpret_cast<JSClassRef>(JNIJSCJSClass::HANDLE.get(env, clazz));
        }

        auto shared_data = ujr::shared_data_for_class(js_class);
        auto *private_data = shared_data
            ? new ujr::JSJavaPrivateData(shared_data, env, ujr::JniLocalRef<jobject>::null(env))
            : nullptr;
        auto js_object = JSObjectMake(context, js_class, private_data);
        if (!js_object) delete private_data;
        else if (shared_data) ujr::register_class_static_methods(context, js_object, shared_data);

        auto j_object = ujr::JSObject::wrap(env, context, js_object).leak();

        return j_object;
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeArray(
    JNIEnv *env, jobject self, jobjectArray arguments
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto j_arguments = env.wrap_argument(arguments);

        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        auto js_arguments = ujr::JSUtil::value_array_to_vector(env, j_arguments);

        JSValueRef exception = nullptr;
        auto js_array = JSObjectMakeArray(
            context,
            js_arguments.size(),
            js_arguments.size() > 0 ? js_arguments.data() : nullptr,
            &exception
        );

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);

        return ujr::JSObject::wrap(env, context, js_array).leak();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeDate(
    JNIEnv *env, jobject self, jobjectArray arguments
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto j_arguments = env.wrap_argument(arguments);

        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        auto js_arguments = ujr::JSUtil::value_array_to_vector(env, j_arguments);

        JSValueRef exception = nullptr;
        auto js_date = JSObjectMakeDate(
            context,
            js_arguments.size(),
            js_arguments.size() > 0 ? js_arguments.data() : nullptr,
            &exception
        );

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);

        return ujr::JSObject::wrap(env, context, js_date).leak();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeError(
    JNIEnv *env, jobject self, jobjectArray arguments
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto j_arguments = env.wrap_argument(arguments);

        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        auto js_arguments = ujr::JSUtil::value_array_to_vector(env, j_arguments);

        JSValueRef exception = nullptr;
        auto js_error = JSObjectMakeError(
            context,
            js_arguments.size(),
            js_arguments.size() > 0 ? js_arguments.data() : nullptr,
            &exception
        );

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);

        return ujr::JSObject::wrap(env, context, js_error).leak();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeRegExp(
    JNIEnv *env, jobject self, jobjectArray arguments
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto j_arguments = env.wrap_argument(arguments);

        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        auto js_arguments = ujr::JSUtil::value_array_to_vector(env, j_arguments);

        JSValueRef exception = nullptr;
        auto js_regexp = JSObjectMakeRegExp(
            context,
            js_arguments.size(),
            js_arguments.size() > 0 ? js_arguments.data() : nullptr,
            &exception
        );

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);

        return ujr::JSObject::wrap(env, context, js_regexp).leak();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeFunction(
    JNIEnv *env,
    jobject self,
    jstring name,
    jobjectArray parameter_names,
    jstring body,
    jstring source_url,
    jint starting_line_number
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto j_name = env.wrap_argument(name);
        auto j_parameter_names = env.wrap_argument(parameter_names);
        auto j_body = env.wrap_argument(body);
        auto j_source_url = env.wrap_argument(source_url);

        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));

        jsize js_parameter_names_length = env->GetArrayLength(j_parameter_names);

        std::vector<ujr::JSStringHolder> parameter_name_holders;
        std::vector<JSStringRef> js_parameter_names;
        parameter_name_holders.reserve(js_parameter_names_length);
        js_parameter_names.reserve(js_parameter_names_length);
        for (jsize i = 0; i < js_parameter_names_length; i++) {
            auto j_parameter_name
                = env.wrap_argument(reinterpret_cast<jstring>(env->GetObjectArrayElement(j_parameter_names, i)));
            parameter_name_holders.emplace_back(ujr::JSString::from_java(env, j_parameter_name));
            js_parameter_names.push_back(parameter_name_holders.back().get());
        }

        ujr::JSStringHolder js_name(j_name.is_valid() ? ujr::JSString::from_java(env, j_name) : nullptr);
        ujr::JSStringHolder js_body(ujr::JSString::from_java(env, j_body));
        ujr::JSStringHolder js_source_url(
            j_source_url.is_valid() ? ujr::JSString::from_java(env, j_source_url) : nullptr
        );

        JSValueRef exception = nullptr;
        auto js_function = JSObjectMakeFunction(
            context,
            js_name.get(),
            js_parameter_names_length,
            js_parameter_names.empty() ? nullptr : js_parameter_names.data(),
            js_body.get(),
            js_source_url.get(),
            starting_line_number,
            &exception
        );

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);

        return ujr::JSObject::wrap(env, context, js_function).leak();
    });
}

JNIEXPORT jobject JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeEvaluateScript(
    JNIEnv *env, jobject self, jstring script, jobject this_object, jstring source_url, jint starting_line_number
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto j_script = env.wrap_argument(script);
        auto j_this_object = env.wrap_argument(this_object);
        auto j_source_url = env.wrap_argument(source_url);
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));

        auto js_string = ujr::JSString::from_java(env, j_script);
        auto js_this = j_this_object.is_valid()
            ? reinterpret_cast<JSObjectRef>(ujr::native_access::JNIJSCJSValue::HANDLE.get(env, j_this_object))
            : nullptr;
        auto js_source_url = j_source_url.is_valid() ? ujr::JSString::from_java(env, j_source_url) : nullptr;

        JSValueRef exception = nullptr;
        auto js_value = JSEvaluateScript(context, js_string, js_this, js_source_url, starting_line_number, &exception);

        JSStringRelease(js_string);

        if (js_source_url) {
            JSStringRelease(js_source_url);
        }

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);

        return ujr::JSValue::wrap(env, context, js_value).leak();
    });
}

JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeCheckScriptSyntax(
    JNIEnv *env, jobject self, jstring script, jstring source_url, jint starting_line_number
) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto j_script = env.wrap_argument(script);
        auto j_source_url = env.wrap_argument(source_url);
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));

        auto js_string = ujr::JSString::from_java(env, j_script);
        auto js_source_url = j_source_url.is_valid() ? ujr::JSString::from_java(env, j_source_url) : nullptr;

        JSValueRef exception = nullptr;
        JSCheckScriptSyntax(context, js_string, js_source_url, starting_line_number, &exception);

        JSStringRelease(js_string);

        if (js_source_url) {
            JSStringRelease(js_source_url);
        }

        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);
    });
}

JNIEXPORT void JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeCollectGarbage(JNIEnv *env, jobject self) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;

        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        JSGarbageCollect(context);
    });
}

namespace ujr {
    JniLocalRef<jobject> JSContext::wrap(const JniEnv &env, JSContextRef context) {
        auto global_context = JSContextGetGlobalContext(context);
        JSGlobalContextRetain(global_context);
        return JSGlobalContext::wrap(env, global_context);
    }
} // namespace ujr

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeTypedError(
    JNIEnv *env, jobject self, jint type, jstring message) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        if (type < kJSTypedError_Error || type > kJSTypedError_EvalError)
            throw std::invalid_argument("Invalid JavaScript error category");
        ujr::JSStringHolder text(message ? ujr::JSString::from_java(env, env.wrap_argument(message)) : nullptr);
        auto error = JSObjectMakeTypedError(context, static_cast<JSTypedErrorType>(type), text);
        if (!error) throw std::runtime_error("JavaScriptCore could not create an error");
        return ujr::JSObject::wrap(env, context, error).leak();
    });
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeObjectWithProperties(
    JNIEnv *env, jobject self, jobjectArray names, jobjectArray input_values) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        ujr::UTF8PropertyNames properties(env, names);
        auto values = ujr::checked_js_values(env, context, input_values);
        JSValueRef exception = nullptr;
        auto object = JSObjectMakeWithPropertiesUTF8(context, properties.pointers.data(), values.data(), values.size(), &exception);
        ujr::JniJavaScriptValueException::throw_if_valid(context, exception);
        if (!object) throw std::runtime_error("JavaScriptCore could not create an object with properties");
        return ujr::JSObject::wrap(env, context, object).leak();
    });
}


namespace {
    struct JavaFunctionData {
        ujr::JniGlobalRef<jobject> callback;
        ujr::JniGlobalRef<jstring> name;
        JavaFunctionData(ujr::JniEnv env, jobject callback, jstring name)
            : callback(env.wrap_argument(callback).clone_as_global()),
              name(env.wrap_argument(name).clone_as_global()) {}
    };
    void finalize_java_function(void *data) {
        // SDK holds the context-group lock. Only delete JNI references here: no JSC calls.
        delete static_cast<JavaFunctionData *>(data);
    }
    JSValueRef call_java_function(JSContextRef context, void *data, JSObjectRef function,
            JSObjectRef this_object, size_t argument_count, const JSValueRef arguments[], JSValueRef *exception) {
        if (exception) *exception = nullptr;
        try {
            auto env = ujr::JniEnv::from_thread();
            auto &state = *static_cast<JavaFunctionData *>(data);
            auto j_context = ujr::JSContext::wrap(env, context);
            auto j_function = ujr::JSObject::wrap(env, context, function);
            auto j_this = ujr::JSObject::wrap(env, context, this_object);
            std::vector<JSValueRef> values;
            if (argument_count) values.assign(arguments, arguments + argument_count);
            auto j_arguments = ujr::wrap_js_values(env, context, values);
            auto result = ujr::native_access::JNIJSCFunctionCallback::CALL.invoke(
                    env, state.callback, j_context, state.name.get(), j_function, j_this, j_arguments);
            auto value = ujr::checked_js_value(env, context, result);
            if (!value) throw std::invalid_argument("Java function callback returned a null value");
            return value;
        } catch (const ujr::JniJavaScriptValueException &error) {
            if (exception) {
                if (JSContextGetGroup(context) == JSContextGetGroup(error.get_context())) {
                    *exception = error.get_value();
                } else {
                    ujr::JSStringHolder message(JSStringCreateWithUTF8CString("Callback exception belongs to a different JavaScript context group"));
                    *exception = JSObjectMakeTypedError(context, kJSTypedError_TypeError, message);
                }
            }
        } catch (const ujr::JniException &error) {
            if (exception) {
                try {
                    auto env = ujr::JniEnv::from_thread();
                    auto throwable = error.translate_to_java();
                    static ujr::JniClass<"java/lang/Throwable"> throwable_class;
                    static ujr::JniInstanceMethod<decltype(throwable_class), "toString", jstring> to_string(throwable_class);
                    auto text = to_string.invoke(env, throwable);
                    ujr::JSStringHolder message(ujr::JSString::from_java(env, text));
                    *exception = JSObjectMakeTypedError(context, kJSTypedError_Error, message);
                } catch (...) {
                    ujr::JSStringHolder message(JSStringCreateWithUTF8CString("Java function callback failed"));
                    *exception = JSObjectMakeTypedError(context, kJSTypedError_Error, message);
                }
            }
        } catch (const std::exception &error) {
            if (exception) {
                ujr::JSStringHolder message(JSStringCreateWithUTF8CString(error.what()));
                *exception = JSObjectMakeTypedError(context, kJSTypedError_Error, message);
            }
        } catch (...) {
            if (exception) {
                ujr::JSStringHolder message(JSStringCreateWithUTF8CString("Java function callback failed"));
                *exception = JSObjectMakeTypedError(context, kJSTypedError_Error, message);
            }
        }
        return JSValueMakeUndefined(context);
    }
}

JNIEXPORT jobject JNICALL
Java_net_gamatron_ujr_platform_jni_impl_javascript_JNIJSCJSContext_nativeMakeFunctionWithData(
    JNIEnv *env, jobject self, jstring name, jobject callback) {
    return ujr::jni_entry_guard(env, [&](auto env) {
        using ujr::native_access::JNIJSCJSContext;
        auto context = reinterpret_cast<JSContextRef>(JNIJSCJSContext::HANDLE.get(env, self));
        auto data = std::make_unique<JavaFunctionData>(env, callback, name);
        ujr::JSStringHolder text(name ? ujr::JSString::from_java(env, env.wrap_argument(name)) : nullptr);
        auto function = JSObjectMakeFunctionWithData(context, text, call_java_function, data.get(), finalize_java_function);
        if (!function) throw std::runtime_error("JavaScriptCore could not create a function with data");
        data.release(); // SDK now owns finalization, including if wrapping the result fails.
        return ujr::JSObject::wrap(env, context, function).leak();
    });
}
