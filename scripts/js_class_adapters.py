"""SDK native class callbacks and instance ownership adapters."""

def generate(emit):
    emit('ulJSAPIRegisterClass', 'ULJSAPI', 'registerClass', 'boolean', [('String','path'), ('DomJSClass','definition')], '''
auto name = dom_js_api_string(env, path, "path");
return ulJSAPIRegisterClass(reinterpret_cast<ULJSAPI>(handle), name.data(), reinterpret_cast<ULJSClass>(definition));''')
    emit('ulJSClassSetConstructor', 'ULJSClass', 'setConstructor', 'boolean', [('java.util.function.Function<DomJSCall, DomJSConstruction>','callback')], '''
auto data = callback ? std::make_unique<DomCallback>(env.wrap_argument(callback).clone_as_global()) : nullptr;
return ulJSClassSetConstructor(reinterpret_cast<ULJSClass>(handle), callback ? dom_js_class_construct : nullptr, data.release(), dom_destroy_callback);''', doc='The call is borrowed. A returned construction transfers its holder to the SDK; null fails construction. DomJSThrow transfers a script exception.')
    emit('ulJSClassSetDestructor', 'ULJSClass', 'setDestructor', 'boolean', [('java.util.function.LongConsumer','callback')], '''
auto data = callback ? std::make_unique<DomCallback>(env.wrap_argument(callback).clone_as_global()) : nullptr;
return ulJSClassSetDestructor(reinterpret_cast<ULJSClass>(handle), callback ? dom_js_class_destruct : nullptr, data.release(), dom_destroy_callback);''', doc='Releases destructor-owned instances once on the renderer thread. Do not enter JavaScript from this callback.')
    emit('ulJSClassAddMethod', 'ULJSClass', 'addMethod', 'boolean', [('String','name'), ('java.util.function.Function<DomJSInstanceCall, DomJSValue>','callback'), ('int','attributes')], '''
auto text = dom_js_api_string(env, name, "name");
auto data = std::make_unique<DomCallback>(env.wrap_argument(callback).require_non_null_argument("callback").clone_as_global());
return ulJSClassAddMethod(reinterpret_cast<ULJSClass>(handle), text.data(), dom_js_class_method, data.release(), dom_destroy_callback, static_cast<unsigned>(attributes));''', doc='Return/throw values are consumed; call handles are borrowed. Detached receivers never invoke the callback.')
    emit('ulJSClassAddProperty', 'ULJSClass', 'addProperty', 'boolean', [('String','name'), ('java.util.function.Function<DomJSInstanceContext, DomJSValue>','getter'), ('java.util.function.BiPredicate<DomJSInstanceContext, DomJSValue>','setter')], '''
auto text = dom_js_api_string(env, name, "name");
auto handlers = ujr::JniLocalRef<jobject>::wrap(env, dom_value(env, "net/gamatron/ujr/platform/jni/dom/JNIDomJSClassProperty", "(Ljava/util/function/Function;Ljava/util/function/BiPredicate;)V", getter, setter));
auto data = std::make_unique<DomCallback>(handlers.clone_as_global());
return ulJSClassAddProperty(reinterpret_cast<ULJSClass>(handle), text.data(), dom_js_class_get, setter ? dom_js_class_set : nullptr, data.release(), dom_destroy_callback);''', doc='Getter returns are consumed. Setter receives a borrowed value; false throws a TypeError. Null setter makes it readonly.')
    emit('ulJSClassAddStaticMethod', 'ULJSClass', 'addStaticMethod', 'boolean', [('String','name'), ('java.util.function.Function<DomJSCall, DomJSValue>','callback')], '''
auto text = dom_js_api_string(env, name, "name");
auto data = std::make_unique<DomCallback>(env.wrap_argument(callback).require_non_null_argument("callback").clone_as_global());
return ulJSClassAddStaticMethod(reinterpret_cast<ULJSClass>(handle), text.data(), dom_js_function, data.release(), dom_destroy_callback);''')
    emit('ulCreateJSObjectWithClass', 'ULJSContext', 'createObjectWithClass', 'DomJSValue', [('DomJSClass','definition'), ('long','instance'), ('boolean','adopt')], '''
if (!instance) throw std::invalid_argument("Null native instance");
return reinterpret_cast<jlong>(ulCreateJSObjectWithClass(reinterpret_cast<ULJSContext>(handle), reinterpret_cast<ULJSClass>(definition), reinterpret_cast<void*>(instance), adopt));''', doc='Opaque nonzero instance identity. An adopted wrapper uses the class destructor. Keep non-owning instances alive until detach or page teardown.')
    emit('ulCreateJSObjectWithClassHolder', 'ULJSContext', 'createObjectWithClassHolder', 'DomJSClassObject', [('DomJSClass','definition'), ('long','instance'), ('AutoCloseable','holder')], '''
if (!instance) throw std::invalid_argument("Null native instance");
auto data = std::make_unique<DomJSHolder>(env.wrap_argument(holder).require_non_null_argument("holder").clone_as_global());
bool taken = false;
auto value = ulCreateJSObjectWithClassHolder(reinterpret_cast<ULJSContext>(handle), reinterpret_cast<ULJSClass>(definition), reinterpret_cast<void*>(instance), data.get(), dom_js_holder_destroy, &taken);
if (taken) data.release();
return dom_js_class_object(env, value, taken);''', doc='Transfers the holder only when holderTaken is true. Otherwise it remains yours. The returned value is owning; null value means no live context.')
    emit('ulJSObjectGetInstance', 'ULJSValue', 'getInstance', 'long', [('DomJSClass','definition')], '''
return reinterpret_cast<jlong>(ulJSObjectGetInstance(reinterpret_cast<ULJSValue>(handle), reinterpret_cast<ULJSClass>(definition)));''')
    emit('ulJSObjectGetInstanceState', 'ULJSValue', 'getInstanceState', 'int', [('DomJSClass','definition')], '''
return static_cast<jint>(ulJSObjectGetInstanceState(reinterpret_cast<ULJSValue>(handle), reinterpret_cast<ULJSClass>(definition)));''')
    emit('ulJSObjectGetInstanceHolder', 'ULJSValue', 'getInstanceHolder', 'AutoCloseable', [('DomJSClass','definition')], '''
auto data = DomJSHolder::checked(ulJSObjectGetInstanceHolder(reinterpret_cast<ULJSValue>(handle), reinterpret_cast<ULJSClass>(definition)));
if (!data) return nullptr;
auto result = env->NewLocalRef(data->callback.get()); ujr::JniException::throw_if_pending(env); return result;''', doc='Returns the borrowed Java holder supplied through these bindings. It stays owned by the SDK; do not close it.')
    emit('ulJSObjectDetachInstance', 'ULJSValue', 'detachInstance', 'DomJSDetachedInstance', [('DomJSClass','definition'), ('boolean','takeHolder')], '''
void* raw_holder = nullptr;
auto instance = ulJSObjectDetachInstance(reinterpret_cast<ULJSValue>(handle), reinterpret_cast<ULJSClass>(definition), takeHolder ? &raw_holder : nullptr);
std::unique_ptr<DomJSHolder> holder(DomJSHolder::checked(raw_holder));
auto result = dom_value(env, "net/gamatron/ujr/api/dom/DomJSDetachedInstance", "(JLjava/lang/AutoCloseable;)V", reinterpret_cast<jlong>(instance), holder ? holder->callback.get() : nullptr);
return result;''', doc='Detaches the wrapper. takeHolder transfers an unprotected holder back to Java; false schedules its release. While protected, ownership stays with the SDK. Track adopted/non-owning provenance yourself.')
    emit('ulJSObjectProtectInstance', 'ULJSValue', 'protectInstance', 'DomJSProtectedInstance', [('DomJSClass','definition')], '''
return reinterpret_cast<jlong>(ulJSObjectProtectInstance(reinterpret_cast<ULJSValue>(handle), reinterpret_cast<ULJSClass>(definition)));''', doc='Keeps native ownership across collection, detach and navigation. Close the returned token exactly once; closing is allowed from any thread.')
    emit('ulJSObjectSetExternalMemoryHint', 'ULJSValue', 'setExternalMemoryHint', 'boolean', [('long','bytes')], '''
if (bytes < 0) throw std::invalid_argument("Negative external memory hint");
return ulJSObjectSetExternalMemoryHint(reinterpret_cast<ULJSValue>(handle), static_cast<size_t>(bytes));''')
