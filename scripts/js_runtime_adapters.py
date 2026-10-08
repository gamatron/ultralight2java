"""Scoped callbacks and copied outputs for CAPI_JSRuntime."""

def generate(emit):
    emit('ulJSContextGetJSContextRef', 'ULJSContext', 'collectGarbage', 'boolean', [], '''
auto context = ulJSContextGetJSContextRef(reinterpret_cast<ULJSContext>(handle));
if (!context) return false;
JSGarbageCollect(context);
return true;''', doc='Requests JavaScriptCore garbage collection synchronously through the borrowed raw context. False when the page is gone; true does not guarantee that every unreachable object was reclaimed.')
    emit('ulCreateJSWeakRef', 'ULJSValue', 'createWeakRef', 'DomJSWeakRef', [], '''
return reinterpret_cast<jlong>(ulCreateJSWeakRef(reinterpret_cast<ULJSValue>(handle)));''')
    emit('ulJSWeakRefLock', 'ULJSWeakRef', 'lock', 'DomJSValue', [], '''
return reinterpret_cast<jlong>(ulJSWeakRefLock(reinterpret_cast<ULJSWeakRef>(handle)));''')
    emit('ulJSWeakRefSetCollectedCallback', 'ULJSWeakRef', 'setCollectedCallback', 'void', [('java.util.function.Consumer<DomJSContext>','callback')], '''
auto value = env.wrap_argument(callback);
auto data = value.is_valid() ? std::make_unique<DomCallback>(value.clone_as_global()) : nullptr;
auto native_callback = data ? dom_js_context_task : nullptr;
ulJSWeakRefSetCollectedCallback(reinterpret_cast<ULJSWeakRef>(handle), native_callback, data.release(), dom_destroy_callback);''')
    emit('ulJSContextAddDestroyedCallback', 'ULJSContext', 'addDestroyedCallback', 'void', [('java.util.function.Consumer<DomJSContext>','callback')], '''
auto data = std::make_unique<DomCallback>(env.wrap_argument(callback).require_non_null_argument("callback").clone_as_global());
ulJSContextAddDestroyedCallback(reinterpret_cast<ULJSContext>(handle), dom_js_context_task, data.release(), dom_destroy_callback);''', doc='Runs on the renderer thread with a borrowed, already dead context. Use for cleanup, not script execution.')
    emit('ulJSContextPostTask', 'ULJSContext', 'postTask', 'void', [('java.util.function.Consumer<DomJSContext>','callback')], '''
auto data = std::make_unique<DomCallback>(env.wrap_argument(callback).require_non_null_argument("callback").clone_as_global());
ulJSContextPostTask(reinterpret_cast<ULJSContext>(handle), dom_js_context_task, data.release(), dom_destroy_callback);''', doc='Post from any thread using an owning context. Runs later on the renderer thread with a callback-scoped live context. Skipped if the page goes away.', any_thread=True)
    emit('ulJSRunOnWorker', 'ULJSContext', 'runOnWorker', 'void', [('Runnable','work'), ('Runnable','complete')], '''
auto data = std::make_unique<DomJSWorker>(env, work, complete);
ulJSRunOnWorker(dom_js_worker_run, dom_js_worker_finish, data.release(), dom_js_worker_destroy);''', doc='Submit from any thread. Work must not access page APIs. Completion (nullable) runs on the renderer thread, even if the page goes away. Work errors propagate at completion.', any_thread=True)
    emit('ulJSContextGetHandleStats', 'ULJSContext', 'getHandleStats', 'DomJSHandleStats', [], '''
ULJSHandleStats stats{};
if (!ulJSContextGetHandleStats(reinterpret_cast<ULJSContext>(handle), &stats)) return nullptr;
auto counts = ujr::JniLocalRef<jlongArray>::wrap(env, env->NewLongArray(kULJSType_Count)); ujr::JniException::throw_if_pending(env);
jlong values[kULJSType_Count];
for (size_t i = 0; i < kULJSType_Count; ++i) values[i] = static_cast<jlong>(stats.values_by_type[i]);
env->SetLongArrayRegion(counts.get(), 0, kULJSType_Count, values); ujr::JniException::throw_if_pending(env);
return dom_value(env, "net/gamatron/ujr/api/dom/DomJSHandleStats", "(J[JJ)V", static_cast<jlong>(stats.total_values), counts.get(), static_cast<jlong>(stats.weak_refs));''')
