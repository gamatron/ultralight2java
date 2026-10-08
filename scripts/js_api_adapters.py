"""Callback/output adapters for JS namespaces and promises."""

def generate(emit):
    emit('ulJSAPIEmitEvent', 'ULJSAPI', 'emitEvent', 'void', [('String','path'), ('java.util.function.Function<DomJSContext, DomJSValue[]>','arguments')], '''
auto name = dom_js_api_string(env, path, "path");
auto data = std::make_unique<DomCallback>(env.wrap_argument(arguments).require_non_null_argument("arguments").clone_as_global());
ulJSAPIEmitEvent(reinterpret_cast<ULJSAPI>(handle), name.data(), dom_js_event_args, data.release(), dom_destroy_callback);''', any_thread=True, doc='Post from any thread. The factory runs once per receiving page on the renderer thread, returning up to 16 consumed values. Null entries become undefined.')
    emit('ulJSAPIEmitEventJSON', 'ULJSAPI', 'emitEventJSON', 'void', [('String','path'), ('String','argumentsJSON')], '''
auto name = dom_js_api_string(env, path, "path");
auto json = argumentsJSON ? dom_js_api_string(env, argumentsJSON, "argumentsJSON") : ultralight::String8();
ulJSAPIEmitEventJSON(reinterpret_cast<ULJSAPI>(handle), name.data(), argumentsJSON ? json.data() : nullptr);''', any_thread=True)
    emit('ulJSAPIBindProperty', 'ULJSAPI', 'bindProperty', 'boolean', [('String','path'), ('java.util.function.Function<DomJSContext, DomJSValue>','getter'), ('java.util.function.BiPredicate<DomJSContext, DomJSValue>','setter')], '''
auto name = dom_js_api_string(env, path, "path");
auto handlers = ujr::JniLocalRef<jobject>::wrap(env, dom_value(env, "net/gamatron/ujr/platform/jni/dom/JNIDomJSProperty", "(Ljava/util/function/Function;Ljava/util/function/BiPredicate;)V", getter, setter));
auto data = std::make_unique<DomCallback>(handlers.clone_as_global());
return ulJSAPIBindProperty(reinterpret_cast<ULJSAPI>(handle), name.data(), dom_js_property_get, setter ? dom_js_property_set : nullptr, data.release(), dom_destroy_callback);''', doc='Getter values and DomJSThrow values are consumed. The setter borrows its value and returns whether to accept it. A null setter makes the property read-only.')
    emit('ulJSAPIBindAsyncFunction', 'ULJSAPI', 'bindAsyncFunction', 'boolean', [('String','path'), ('java.util.function.Consumer<DomJSAsyncCall>','callback')], '''
auto name = dom_js_api_string(env, path, "path");
auto data = std::make_unique<DomCallback>(env.wrap_argument(callback).require_non_null_argument("callback").clone_as_global());
return ulJSAPIBindAsyncFunction(reinterpret_cast<ULJSAPI>(handle), name.data(), dom_js_async, data.release(), dom_destroy_callback);''', doc='The call handles are borrowed; the callback owns its resolver. Complete and close it, potentially from a worker. DomJSThrow rejects the promise; other Java failures close the resolver and propagate.')
    emit('ulJSAPIGetCallDiagnostics', 'ULJSContext', 'getCallDiagnostics', 'int', [], '''
return static_cast<jint>(ulJSAPIGetCallDiagnostics());''')
    emit('ulJSAPIEmitDiagnostic', 'ULJSContext', 'emitDiagnostic', 'void', [('String','message')], '''
auto text = dom_js_api_string(env, message, "message");
ulJSAPIEmitDiagnostic(reinterpret_cast<ULJSContext>(handle), text.data());''')
    emit('ulJSAPIGetDiagnosticsAPI', 'ULJSContext', 'getDiagnosticsAPI', 'DomJSAPI', [], '''
return reinterpret_cast<jlong>(ulJSAPIGetDiagnosticsAPI());''')
    emit('ulJSAPIBindFunction', 'ULJSAPI', 'bindFunction', 'boolean', [('String','path'), ('java.util.function.Function<DomJSCall, DomJSValue>','callback')], '''
auto name = dom_js_api_string(env, path, "path");
auto data = std::make_unique<DomCallback>(env.wrap_argument(callback).require_non_null_argument("callback").clone_as_global());
return ulJSAPIBindFunction(reinterpret_cast<ULJSAPI>(handle), name.data(), dom_js_function, data.release(), dom_destroy_callback);''')
    emit('ulCreateJSPromise', 'ULJSContext', 'createPromise', 'DomJSPromise', [], '''
ULJSPromiseResolver resolver = nullptr;
auto value = ulCreateJSPromise(reinterpret_cast<ULJSContext>(handle), &resolver);
if (!value) return nullptr;
auto type = ujr::JniLocalRef<jclass>::wrap(env, env->FindClass("net/gamatron/ujr/platform/jni/dom/JNIDomJSCallbacks"));
try { ujr::JniException::throw_if_pending(env); }
catch (...) { ulDestroyJSValue(value); ulDestroyJSPromiseResolver(resolver); throw; }
auto method = env->GetStaticMethodID(type.get(), "wrapPromise", "(JJ)Lnet/gamatron/ujr/api/dom/DomJSPromise;");
try { ujr::JniException::throw_if_pending(env); }
catch (...) { ulDestroyJSValue(value); ulDestroyJSPromiseResolver(resolver); throw; }
auto result = env->CallStaticObjectMethod(type.get(), method, reinterpret_cast<jlong>(value), reinterpret_cast<jlong>(resolver)); ujr::JniException::throw_if_pending(env);
return result;''')
    emit('ulJSPromiseThen', 'ULJSValue', 'promiseThen', 'boolean', [('java.util.function.Consumer<DomJSPromiseSettled>','callback')], '''
auto data = std::make_unique<DomCallback>(env.wrap_argument(callback).require_non_null_argument("callback").clone_as_global());
return ulJSPromiseThen(reinterpret_cast<ULJSValue>(handle), dom_js_settled, data.release(), dom_destroy_callback);''')
    emit('ulJSPromiseResolverComplete', 'ULJSPromiseResolver', 'complete', 'void', [('java.util.function.Function<DomJSContext, DomJSValue>','callback')], '''
auto data = std::make_unique<DomCallback>(env.wrap_argument(callback).require_non_null_argument("callback").clone_as_global());
ulJSPromiseResolverComplete(reinterpret_cast<ULJSPromiseResolver>(handle), dom_js_complete, data.release(), dom_destroy_callback);''', any_thread=True, doc='Settle from any thread with a value created later on the renderer thread. Returned/thrown values are consumed. Skipped if the page disappears.')
    emit('ulJSPromiseResolverIsDetached', 'ULJSPromiseResolver', 'isDetached', 'boolean', [], '''
return ulJSPromiseResolverIsDetached(reinterpret_cast<ULJSPromiseResolver>(handle));''', any_thread=True)
