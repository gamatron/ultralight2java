"""Output adapters for SDK 2 page JavaScript handles, distinct from raw JavaScriptCore."""

def generate(emit):
    emit('ulJSContextGetJSContextRef', 'ULJSContext', 'withJSContextRef', 'boolean', [('java.util.function.LongConsumer','consumer')], '''
auto callback = env.wrap_argument(consumer).require_non_null_argument("consumer");
auto context = ulJSContextGetJSContextRef(reinterpret_cast<ULJSContext>(handle));
if (!context) return false;
auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/util/function/LongConsumer")); ujr::JniException::throw_if_pending(env);
auto accept = env->GetMethodID(type.get(), "accept", "(J)V"); ujr::JniException::throw_if_pending(env);
env->CallVoidMethod(callback.get(), accept, reinterpret_cast<jlong>(context)); ujr::JniException::throw_if_pending(env);
return true;''')
    emit('ulCreateJSFunction', 'ULJSContext', 'createFunction', 'DomJSValue', [('String','name'), ('java.util.function.Function<DomJSCall, DomJSValue>','callback')], '''
auto name_utf8 = ultralight::String(env.wrap_argument(name).require_non_null_argument("name").to_utf16()).utf8();
if (name_utf8.length() && std::memchr(name_utf8.data(), 0, name_utf8.length())) throw std::invalid_argument("Embedded NUL in function name");
auto function = std::make_unique<DomCallback>(env.wrap_argument(callback).require_non_null_argument("callback").clone_as_global());
return reinterpret_cast<jlong>(ulCreateJSFunction(reinterpret_cast<ULJSContext>(handle), name_utf8.data(), dom_js_function, function.release(), dom_destroy_callback));''')
    emit('ulJSObjectGetOwnEntries', 'ULJSValue', 'getOwnEntries', 'DomJSOwnEntries', [('int','capacity')], '''
if (capacity < 0) throw std::invalid_argument("Negative entry capacity");
struct Names { std::vector<ULString> values; ~Names() { for (auto value : values) if (value) ulDestroyString(value); } } names;
names.values.resize(capacity, nullptr);
DomJSValues values(capacity);
size_t total = 0;
DomJSException exception;
bool success = ulJSObjectGetOwnEntries(reinterpret_cast<ULJSValue>(handle), names.values.data(), values.values.data(), capacity, &total, &exception.value);
ujr::CallbackFailure::rethrow();
if (exception.value) dom_js_error(env, exception.value);
if (!success) return nullptr;
auto count = static_cast<jsize>(std::min(total, static_cast<size_t>(capacity)));
auto string_class = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/String")); ujr::JniException::throw_if_pending(env);
auto copied_names = ujr::JniLocalRef<jobjectArray>::wrap(env, env->NewObjectArray(count, string_class.get(), nullptr)); ujr::JniException::throw_if_pending(env);
for (jsize i = 0; i < count; i++) {
    auto name = names.values[i]; names.values[i] = nullptr;
    auto copied = ujr::JniLocalRef<jstring>::wrap(env, dom_string(env, name));
    env->SetObjectArrayElement(copied_names.get(), i, copied.get()); ujr::JniException::throw_if_pending(env);
}
values.values.resize(count);
auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/platform/jni/dom/JNIDomJSValue")); ujr::JniException::throw_if_pending(env);
auto method = env->GetStaticMethodID(type.get(), "wrapEntries", "([Ljava/lang/String;[JJ)Lnet/gamatron/ujr/api/dom/DomJSOwnEntries;"); ujr::JniException::throw_if_pending(env);
auto handles = ujr::JniLocalRef<jlongArray>::wrap(env, values.transfer(env));
auto result = env->CallStaticObjectMethod(type.get(), method, copied_names.get(), handles.get(), static_cast<jlong>(total)); ujr::JniException::throw_if_pending(env);
return result;''')
    emit('ulJSValueGetUTF8', 'ULJSValue', 'getUTF8', 'DomJSUTF8Result', [('int','capacity')], '''
if (capacity < 0) throw std::invalid_argument("Negative UTF-8 capacity");
std::vector<char> buffer(static_cast<size_t>(capacity));
size_t length = 0;
DomJSException exception;
bool success = ulJSValueGetUTF8(reinterpret_cast<ULJSValue>(handle), buffer.data(), buffer.size(), &length, &exception.value);
ujr::CallbackFailure::rethrow();
if (exception.value) dom_js_error(env, exception.value);
auto count = success ? static_cast<jsize>(length) : 0;
auto bytes = ujr::JniLocalRef<jbyteArray>::wrap(env, env->NewByteArray(count)); ujr::JniException::throw_if_pending(env);
if (count) { env->SetByteArrayRegion(bytes.get(), 0, count, reinterpret_cast<const jbyte*>(buffer.data())); } ujr::JniException::throw_if_pending(env);
return dom_value(env, "net/gamatron/ujr/api/dom/DomJSUTF8Result", "(Z[BJ)V", static_cast<jboolean>(success), bytes.get(), static_cast<jlong>(length));''')
    emit('ulJSValueGetErrorDetails', 'ULJSValue', 'getErrorDetails', 'DomJSErrorDetails', [], '''
return dom_js_details(env, reinterpret_cast<ULJSValue>(handle), "net/gamatron/ujr/api/dom/DomJSErrorDetails", true);''')
    emit('ulJSObjectGetProperties', 'ULJSValue', 'getProperties', 'DomJSValue[]', [('String[]','names')], '''
DomStringArray keys(env, names);
DomJSValues values(keys.values.size());
DomJSException exception;
bool success = ulJSObjectGetProperties(reinterpret_cast<ULJSValue>(handle), keys.values.data(), keys.values.size(), values.values.data(), &exception.value);
ujr::CallbackFailure::rethrow();
if (exception.value) dom_js_error(env, exception.value);
return success ? values.transfer(env) : nullptr;''')
    emit('ulCreateJSArray', 'ULJSContext', 'createArray', 'DomJSValue', [('DomJSValue[]','elements')], '''
auto values = dom_js_arguments(env, elements);
return reinterpret_cast<jlong>(ulCreateJSArray(reinterpret_cast<ULJSContext>(handle), values.data(), values.size()));''')
    emit('ulJSFunctionCall', 'ULJSValue', 'call', 'DomJSValue', [('DomJSValue','thisValue'), ('DomJSValue[]','arguments')], '''
auto values = dom_js_arguments(env, arguments);
DomJSException exception;
auto result = ulJSFunctionCall(reinterpret_cast<ULJSValue>(handle), reinterpret_cast<ULJSValue>(thisValue), values.data(), values.size(), &exception.value);
dom_js_callback_failure(result);
if (exception.value) { ulDestroyJSValue(result); dom_js_error(env, exception.value); }
return reinterpret_cast<jlong>(result);''')
    emit('ulCreateJSObjectWithProperties', 'ULJSContext', 'createObjectWithProperties', 'DomJSValue', [('String[]','names'), ('DomJSValue[]','values')], '''
DomStringArray keys(env, names);
auto arguments = dom_js_arguments(env, values);
if (keys.values.size() != arguments.size()) throw std::invalid_argument("Property name/value count differs");
DomJSException exception;
auto result = ulCreateJSObjectWithProperties(reinterpret_cast<ULJSContext>(handle), keys.values.data(), arguments.data(), arguments.size(), &exception.value);
dom_js_callback_failure(result);
if (exception.value) { ulDestroyJSValue(result); dom_js_error(env, exception.value); }
return reinterpret_cast<jlong>(result);''')
    emit('ulDOMElementFromJSValue', 'ULJSValue', 'asElement', 'DomElement', [], '''
return reinterpret_cast<jlong>(ulDOMElementFromJSValue(reinterpret_cast<ULJSValue>(handle)));''')
    emit('ulJSValueToNumber', 'ULJSValue', 'toNumber', 'Double', [], '''
double value = 0;
DomJSException exception;
bool success = ulJSValueToNumber(reinterpret_cast<ULJSValue>(handle), &value, &exception.value);
ujr::CallbackFailure::rethrow();
if (exception.value) dom_js_error(env, exception.value);
if (!success) return nullptr;
auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("java/lang/Double")); ujr::JniException::throw_if_pending(env);
auto method = env->GetStaticMethodID(type.get(), "valueOf", "(D)Ljava/lang/Double;"); ujr::JniException::throw_if_pending(env);
auto result = env->CallStaticObjectMethod(type.get(), method, static_cast<jdouble>(value)); ujr::JniException::throw_if_pending(env);
return result;''')
