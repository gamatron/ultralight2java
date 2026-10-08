"""Typed adapters for output structs that are not direct JNI scalar mappings."""

def generate(emit):
    emit('ulDOMDataContextWithOwnerTurn', 'ULDOMDataContext', 'withOwnerTurn', 'void', [('Runnable','task')], '''
DomCallback callback(env.wrap_argument(task).require_non_null_argument("task").clone_as_global());
ulDOMDataContextWithOwnerTurn(reinterpret_cast<ULDOMDataContext>(handle), [](void* data) {
    ujr::jni_callback_guard([&](auto current) {
        auto type = ujr::JniLocalRef<jclass>::wrap(current, current->FindClass("java/lang/Runnable")); ujr::JniException::throw_if_pending(current);
        auto run = current->GetMethodID(type.get(), "run", "()V"); ujr::JniException::throw_if_pending(current);
        current->CallVoidMethod(static_cast<DomCallback*>(data)->callback.get(), run); ujr::JniException::throw_if_pending(current);
    });
}, &callback);''')
    emit('ulDOMDataBindingGetActionCallback', 'ULDOMDataBinding', 'getActionCallback', 'java.util.function.Consumer<DomDataAction>', [], '''
ULDOMDataActionCallback callback = nullptr; void* data = nullptr;
ulDOMDataBindingGetActionCallback(reinterpret_cast<ULDOMDataBinding>(handle), &callback, &data);
if (!callback) return nullptr;
if (callback != dom_action_callback || !data) throw std::runtime_error("Action callback was not registered by Java");
auto object = static_cast<DomCallback*>(data)->callback.get();
auto type = ujr::JniLocalRef<jclass>::wrap(env, env->GetObjectClass(object)); ujr::JniException::throw_if_pending(env);
auto delegate = env->GetFieldID(type.get(), "delegate", "Ljava/util/function/Consumer;"); ujr::JniException::throw_if_pending(env);
auto result = env->GetObjectField(object, delegate); ujr::JniException::throw_if_pending(env);
return result;''')
    emit('ulDOMDataContextPostActionWithPayload', 'ULDOMDataContext', 'postActionWithPayload', 'boolean', [('DomDataBinding','binding'), ('int','slot'), ('DomDataPayload[]','payload')], '''
if (slot < 0) throw std::invalid_argument("Invalid action slot");
DomPayloadArray fields(env, payload);
return ulDOMDataContextPostActionWithPayload(reinterpret_cast<ULDOMDataContext>(handle), reinterpret_cast<ULDOMDataBinding>(binding), static_cast<unsigned>(slot), fields.values.data(), fields.values.size());''')
    emit('ulDOMDataContextPostActionByName', 'ULDOMDataContext', 'postActionByName', 'boolean', [('String','bindingName'), ('String','actionName'), ('DomDataPayload[]','payload')], '''
auto binding = ultralight::String(env.wrap_argument(bindingName).require_non_null_argument("binding name").to_utf16()).utf8();
auto action = ultralight::String(env.wrap_argument(actionName).require_non_null_argument("action name").to_utf16()).utf8();
if ((binding.length() && std::memchr(binding.data(), 0, binding.length())) || (action.length() && std::memchr(action.data(), 0, action.length()))) throw std::invalid_argument("Embedded NUL in action name");
DomPayloadArray fields(env, payload);
return ulDOMDataContextPostActionByName(reinterpret_cast<ULDOMDataContext>(handle), binding.data(), action.data(), fields.values.data(), fields.values.size());''')
    emit('ulDOMInternStyleProperty', 'ULDOMElement', 'internStyleProperty', 'int', [('String', 'name')], '''
auto text = ultralight::String(env.wrap_argument(name).require_non_null_argument("name").to_utf16()).utf8();
if (text.length() && std::memchr(text.data(), 0, text.length())) throw std::invalid_argument("Embedded NUL in style name");
return ulDOMInternStyleProperty(text.data());''')
    emit('ulDOMReportCallbackException', 'ULDOMDocument', 'reportCallbackException', 'void', [('String','where'), ('String','message')], '''
auto location = ultralight::String(env.wrap_argument(where).require_non_null_argument("where").to_utf16()).utf8();
auto text = message ? ultralight::String(env.wrap_argument(message).to_utf16()).utf8() : ultralight::String8();
if ((location.length() && std::memchr(location.data(), 0, location.length())) || (text.length() && std::memchr(text.data(), 0, text.length()))) throw std::invalid_argument("Embedded NUL in callback message");
ulDOMReportCallbackException(location.data(), message ? text.data() : nullptr);''')
    for attr in [False, True]:
        method = 'GetAttributeUTF8' if attr else 'GetTextContentUTF8'
        prefix = '''auto name_utf8 = ultralight::String(env.wrap_argument(name).require_non_null_argument("name").to_utf16()).utf8();
if (name_utf8.length() && std::memchr(name_utf8.data(), 0, name_utf8.length())) throw std::invalid_argument("Embedded NUL in attribute name");
''' if attr else ''
        call = 'ulDOMElement'+method+'(reinterpret_cast<ULDOMElement>(handle), '+('name_utf8.data(), ' if attr else '')
        emit('ulDOMElement'+method, 'ULDOMElement', method[0].lower()+method[1:], 'byte[]', [('String','name')] if attr else [], prefix+'''
size_t length = 0;
CALLnullptr, 0, &length);
std::vector<char> bytes;
for (int attempt = 0; ; ++attempt) {
    if (length > static_cast<size_t>(INT32_MAX)) throw std::length_error("DOM text too large");
    bytes.resize(length);
    bool success = CALLbytes.data(), bytes.size(), &length);
    if (length <= bytes.size()) {
        if (!success) return nullptr;
        bytes.resize(length); break;
    }
    if (attempt == 7) throw std::runtime_error("DOM text did not stabilize");
}
auto result = env->NewByteArray(static_cast<jsize>(bytes.size())); ujr::JniException::throw_if_pending(env);
auto owned = ujr::JniLocalRef<jbyteArray>::wrap(env, result);
if (!bytes.empty()) env->SetByteArrayRegion(result, 0, static_cast<jsize>(bytes.size()), reinterpret_cast<const jbyte*>(bytes.data()));
ujr::JniException::throw_if_pending(env);
return owned.leak();'''.replace('CALL', call))
    emit('ulDOMDataBindingGetChangeCallback', 'ULDOMDataBinding', 'getChangeCallback', 'java.util.function.BiConsumer<Integer, DomDataValue>', [], '''
ULDOMDataChangeCallback callback = nullptr;
void* data = nullptr;
ulDOMDataBindingGetChangeCallback(reinterpret_cast<ULDOMDataBinding>(handle), &callback, &data);
if (!callback) return nullptr;
if (callback != dom_change_callback || !data) throw std::runtime_error("Change callback was not registered by Java");
auto result = env->NewLocalRef(static_cast<DomCallback*>(data)->callback.get());
ujr::JniException::throw_if_pending(env);
return result;''')
    emit('ulDOMElementGetValidity', 'ULDOMElement', 'getValidity', 'DomValidity', [], '''
ULDOMValidityState state{};
if (!ulDOMElementGetValidity(reinterpret_cast<ULDOMElement>(handle), &state)) return nullptr;
return dom_value(env, "net/gamatron/ujr/api/dom/DomValidity", "(ZZZZZZZZZZZ)V",
    static_cast<jboolean>(state.value_missing), static_cast<jboolean>(state.type_mismatch), static_cast<jboolean>(state.pattern_mismatch),
    static_cast<jboolean>(state.too_long), static_cast<jboolean>(state.too_short), static_cast<jboolean>(state.range_underflow),
    static_cast<jboolean>(state.range_overflow), static_cast<jboolean>(state.step_mismatch), static_cast<jboolean>(state.bad_input),
    static_cast<jboolean>(state.custom_error), static_cast<jboolean>(state.valid));''')
    emit('ulDOMRangeCompareBoundaryPoints', 'ULDOMRange', 'compareBoundaryPoints', 'DomIntResult', [('int','how'), ('DomRange','other')], '''
DomError error;
int comparison = 0;
auto success = ulDOMRangeCompareBoundaryPoints(reinterpret_cast<ULDOMRange>(handle), static_cast<ULDOMRangeCompareHow>(how), reinterpret_cast<ULDOMRange>(other), &comparison, &error.value);
dom_error(env, error.value);
return dom_value(env, "net/gamatron/ujr/api/dom/DomIntResult", "(ZI)V", static_cast<jboolean>(success), static_cast<jint>(comparison));''')
    emit('ulDOMRangeGetClientRects', 'ULDOMRange', 'getClientRects', 'DomRect[]', [], '''
auto range = reinterpret_cast<ULDOMRange>(handle);
size_t count = ulDOMRangeGetClientRects(range, nullptr, 0);
std::vector<ULDOMRect> rects;
for (int attempt = 0; ; ++attempt) {
    if (count > static_cast<size_t>(INT32_MAX)) throw std::length_error("Too many DOM rectangles");
    rects.resize(count);
    count = ulDOMRangeGetClientRects(range, rects.data(), rects.size());
    if (count <= rects.size()) { rects.resize(count); break; }
    if (attempt == 7) throw std::runtime_error("DOM rectangles did not stabilize");
}
auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/api/dom/DomRect")); ujr::JniException::throw_if_pending(env);
auto result = env->NewObjectArray(static_cast<jsize>(count), type.get(), nullptr); ujr::JniException::throw_if_pending(env);
auto owned = ujr::JniLocalRef<jobjectArray>::wrap(env, result);
for (size_t i = 0; i < count; ++i) {
    auto rect = ujr::JniLocalRef<jobject>::wrap(env, dom_rect_to_java(env, rects[i]));
    env->SetObjectArrayElement(result, static_cast<jsize>(i), rect.get()); ujr::JniException::throw_if_pending(env);
}
return owned.leak();''')
    for owner in ['ULDOMDataRecord', 'ULDOMDataTable']:
        emit('ul'+owner[2:]+'GetColor', owner, 'getColor', 'DomColor', [('int','slot')], '''
if (slot < 0) throw std::invalid_argument("Invalid slot");
ULColor color{};
ulOWNERGetColor(reinterpret_cast<OWNER>(handle), static_cast<unsigned int>(slot), &color);
return dom_color_to_java(env, color);'''.replace('ulOWNER', 'ul'+owner[2:]).replace('OWNER', owner))
        emit('ul'+owner[2:]+'GetStyle', owner, 'getStyle', 'DomStyleValue', [('int','slot')], '''
if (slot < 0) throw std::invalid_argument("Invalid slot");
double value = 0;
unsigned int unit = 0;
ulOWNERGetStyle(reinterpret_cast<OWNER>(handle), static_cast<unsigned int>(slot), &value, &unit);
return dom_value(env, "net/gamatron/ujr/api/dom/DomStyleValue", "(DI)V", value, static_cast<jint>(unit));'''.replace('ulOWNER', 'ul'+owner[2:]).replace('OWNER', owner))
    emit('ulDOMDataTypeGetEntryMetadata', 'ULDOMDataType', 'getEntryMetadata', 'DomMetadata', [('int','index'), ('int','metadataIndex')], '''
if (index < 0 || metadataIndex < 0) throw std::invalid_argument("Invalid metadata index");
const char* key = nullptr; const char* value = nullptr;
if (!ulDOMDataTypeGetEntryMetadata(reinterpret_cast<ULDOMDataType>(handle), static_cast<unsigned>(index), static_cast<unsigned>(metadataIndex), &key, &value)) return nullptr;
auto java_key = ujr::JniLocalRef<jstring>::from_utf16(env, ultralight::String(key ? key : "").utf16());
auto java_value = ujr::JniLocalRef<jstring>::from_utf16(env, ultralight::String(value ? value : "").utf16());
return dom_value(env, "net/gamatron/ujr/api/dom/DomMetadata", "(Ljava/lang/String;Ljava/lang/String;)V", java_key.get(), java_value.get());''')
