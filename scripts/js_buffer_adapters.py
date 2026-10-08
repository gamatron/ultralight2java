"""Safe Java adapters for CAPI_JSBuffer: shared direct inputs, copied outputs."""

def generate(emit):
    emit('ulJSValueIsArrayBuffer', 'ULJSValue', 'isArrayBuffer', 'boolean', [], '''
return ulJSValueIsArrayBuffer(reinterpret_cast<ULJSValue>(handle));''')
    emit('ulJSArrayBufferDetach', 'ULJSValue', 'detachArrayBuffer', 'boolean', [], '''
return ulJSArrayBufferDetach(reinterpret_cast<ULJSValue>(handle));''')
    emit('ulJSValueGetTypedArrayType', 'ULJSValue', 'getTypedArrayType', 'int', [], '''
return static_cast<jint>(ulJSValueGetTypedArrayType(reinterpret_cast<ULJSValue>(handle)));''')
    emit('ulJSTypedArrayGetBuffer', 'ULJSValue', 'getTypedArrayBuffer', 'DomJSValue', [], '''
return reinterpret_cast<jlong>(ulJSTypedArrayGetBuffer(reinterpret_cast<ULJSValue>(handle)));''')
    emit('ulCreateJSTypedArray', 'ULJSContext', 'createTypedArray', 'DomJSValue', [('int','type'), ('long','length')], '''
dom_js_require_array_type(type);
if (length < 0 || static_cast<uint64_t>(length) > std::numeric_limits<size_t>::max()) throw std::invalid_argument("Invalid typed array length");
return reinterpret_cast<jlong>(ulCreateJSTypedArray(reinterpret_cast<ULJSContext>(handle), static_cast<ULJSTypedArrayType>(type), static_cast<size_t>(length)));''')
    emit('ulCreateJSTypedArrayFromArrayBuffer', 'ULJSContext', 'createTypedArrayFromArrayBuffer', 'DomJSValue', [('int','type'), ('DomJSValue','arrayBuffer'), ('long','byteOffset'), ('long','length')], '''
dom_js_require_array_type(type);
if (byteOffset < 0 || length < 0 || static_cast<uint64_t>(length) > std::numeric_limits<size_t>::max() || static_cast<uint64_t>(byteOffset) > std::numeric_limits<size_t>::max()) throw std::invalid_argument("Invalid typed array range");
return reinterpret_cast<jlong>(ulCreateJSTypedArrayFromArrayBuffer(reinterpret_cast<ULJSContext>(handle), static_cast<ULJSTypedArrayType>(type), reinterpret_cast<ULJSValue>(arrayBuffer), static_cast<size_t>(byteOffset), static_cast<size_t>(length)));''')
    emit('ulCreateJSArrayBuffer', 'ULJSContext', 'createArrayBuffer', 'DomJSValue', [('byte[]', 'bytes')], '''
DomJSByteInput input(env, bytes);
return reinterpret_cast<jlong>(ulCreateJSArrayBuffer(reinterpret_cast<ULJSContext>(handle), input.bytes.data(), input.bytes.size()));''')
    emit('ulCreateJSArrayBufferFromBuffer', 'ULJSContext', 'createArrayBufferFromBuffer', 'DomJSValue', [('java.nio.ByteBuffer', 'buffer')], '''
DomJSBuffer shared(dom_js_shared_buffer(env, buffer));
return reinterpret_cast<jlong>(ulCreateJSArrayBufferFromBuffer(reinterpret_cast<ULJSContext>(handle), shared.value));''', doc='Shares the remaining range of a writable direct ByteBuffer. Does not change position/limit. Keep reads/writes synchronized with the renderer thread. SDK ownership retains the allocation until release.')
    emit('ulCreateJSTypedArrayFromBuffer', 'ULJSContext', 'createTypedArrayFromBuffer', 'DomJSValue', [('int','type'), ('java.nio.ByteBuffer','buffer')], '''
dom_js_require_array_type(type);
DomJSBuffer shared(dom_js_shared_buffer(env, buffer));
return reinterpret_cast<jlong>(ulCreateJSTypedArrayFromBuffer(reinterpret_cast<ULJSContext>(handle), static_cast<ULJSTypedArrayType>(type), shared.value));''', doc='Shares the remaining range of a writable direct ByteBuffer, which must contain whole elements in native byte order. Does not change position/limit. Keep reads/writes synchronized with the renderer thread.')
    emit('ulJSArrayBufferGetBytes', 'ULJSValue', 'copyArrayBufferBytes', 'byte[]', [], '''
size_t length = 0;
auto bytes = ulJSArrayBufferGetBytes(reinterpret_cast<ULJSValue>(handle), &length);
return dom_js_copy_bytes(env, bytes, length);''', doc='Copies bytes into Java memory; null for an unavailable/non-buffer/detached value. Reading bytes makes the SDK ArrayBuffer non-detachable.')
    emit('ulJSArrayBufferGetBuffer', 'ULJSValue', 'copyArrayBufferViaBuffer', 'byte[]', [], '''
DomJSBuffer buffer(ulJSArrayBufferGetBuffer(reinterpret_cast<ULJSValue>(handle)));
if (!buffer.value) return nullptr;
auto size = ulBufferGetSize(buffer.value);
if (!size) { static const char empty = 0; return dom_js_copy_bytes(env, &empty, 0); }
return dom_js_copy_bytes(env, ulBufferGetData(buffer.value), size);''', doc='Acquires an SDK Buffer, copies its bytes, then destroys the temporary handle. Null for unavailable/non-buffer/detached values. Makes the ArrayBuffer non-detachable.')
    emit('ulJSTypedArrayGetInfo', 'ULJSValue', 'getTypedArrayInfo', 'DomJSTypedArrayInfo', [], '''
ULJSTypedArrayInfo info{};
if (!ulJSTypedArrayGetInfo(reinterpret_cast<ULJSValue>(handle), &info)) return nullptr;
auto bytes = ujr::JniLocalRef<jbyteArray>::wrap(env, dom_js_copy_bytes(env, info.data, info.byte_length));
return dom_value(env, "net/gamatron/ujr/api/dom/DomJSTypedArrayInfo", "(I[BJJJ)V", static_cast<jint>(info.type), bytes.get(), static_cast<jlong>(info.length), static_cast<jlong>(info.byte_length), static_cast<jlong>(info.byte_offset));''')
