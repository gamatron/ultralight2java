"""Generate typed DOM Java/JNI methods directly from the bundled SDK C API.

Run with Python 3: py -3 scripts/generate-dom-bindings.py.
Callbacks, arrays and output structs require handwritten adapters; the report
lists those declarations so omitted API cannot silently disappear.
"""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parent.parent
CORE = ROOT / 'modules/core/src/main/java/net/gamatron/ujr/api/dom'
JNI = ROOT / 'modules/platform-jni/src/main/java/net/gamatron/ujr/platform/jni/dom'
C = ROOT / 'modules/platform-jni/src/main/c/src/DOM.cpp'
HEADERS = ROOT / 'sdk/include/Ultralight/CAPI'
CORE.mkdir(parents=True, exist_ok=True)
JNI.mkdir(parents=True, exist_ok=True)

def write(path, text):
    path.write_text(text, encoding='utf-8', newline='\n')

binding_headers = sorted(HEADERS.glob('CAPI_DOM*.h')) + [HEADERS / 'CAPI_JSValue.h', HEADERS / 'CAPI_JSBuffer.h', HEADERS / 'CAPI_JSRuntime.h', HEADERS / 'CAPI_JSAPI.h', HEADERS / 'CAPI_JSClass.h']
text = '\n'.join(p.read_text(encoding='utf-8') for p in binding_headers)
text = re.sub(r'/\*.*?\*/|//[^\n]*', '', text, flags=re.S)
handles = set(re.findall(r'typedef (?:const )?struct \w+\s*\*\s*(ULDOM\w+);', text)) | {'ULJSContext', 'ULJSValue', 'ULJSWeakRef', 'ULJSAPI', 'ULJSPromiseResolver', 'ULJSClass', 'ULJSProtectedInstance'}
enums = set(re.findall(r'typedef enum\s*\{[^}]*\}\s*(\w+);', text, re.S))
for body, enum_name in re.findall(r'typedef enum\s*\{([^}]*)\}\s*(ULJS\w+);', text, re.S):
    fields = []; value = -1
    for field in body.split(','):
        field = field.strip()
        if not field: continue
        parts = field.split('=', 1)
        if len(parts) == 2:
            expression = parts[1].strip()
            if not re.fullmatch(r'[0-9a-fA-FxX() <>|]+', expression): raise ValueError('Unsupported SDK enum expression: '+expression)
            value = eval(expression, {'__builtins__': {}}, {})
        else: value += 1
        name = parts[0].strip().split('_', 1)[1]
        name = re.sub(r'([a-z0-9])([A-Z])', r'\1_\2', name).upper()
        fields.append('    public static final int '+name+' = '+str(value)+';')
    name = 'Dom'+enum_name[2:]
    write(CORE / (name+'.java'), 'package net.gamatron.ujr.api.dom;\n\n// Generated from SDK '+enum_name+'.\npublic final class '+name+' {\n    private '+name+'() {}\n'+'\n'.join(fields)+'\n}\n')
functions = re.findall(r'ULExport\s+([\w *]+?)\s+(\w+)\s*\((.*?)\);', text, re.S)
functions = [(' '.join(ret.split()), fn, params) for ret, fn, params in functions]
exported_names = {fn for _, fn, _ in functions}
destructors = {t: 'ulDestroy' + t[2:] for t in handles if 'ulDestroy' + t[2:] in exported_names}
# Events are callback-scoped borrowed values, and have no retain/destroy functions.
destructors['ULDOMEvent'] = None
destructors['ULDOMDataType'] = None  # Schema descriptors live for the program.
destructors['ULDOMDataRecord'] = None  # Walk-callback lifetime, inherited by nested records.
destructors['ULDOMDataTable'] = None  # Borrowed data snapshot, guarded by context/binding lifetime.
destructors['ULJSProtectedInstance'] = 'ulJSObjectUnprotectInstance'
handles = set(destructors)
primitive = {'void': ('void', 'void'), 'bool': ('boolean', 'jboolean'),
             'long long': ('long', 'jlong'), 'unsigned long long': ('long', 'jlong'),
             'int64_t': ('long', 'jlong'),
             'size_t': ('long', 'jlong'), 'uint64_t': ('long', 'jlong'),
             'uint32_t': ('long', 'jlong'), 'int32_t': ('int', 'jint'),
             'unsigned int': ('int', 'jint'), 'unsigned': ('int', 'jint'), 'int': ('int', 'jint'),
             'double': ('double', 'jdouble'), 'float': ('float', 'jfloat')}
callbacks = {'ULDOMEventCallback': ('java.util.function.Consumer<DomEvent>', 'dom_event_callback'),
             'ULDOMDataActionCallback': ('java.util.function.Consumer<DomDataAction>', 'dom_action_callback'),
             'ULDOMDataChangeCallback': ('java.util.function.BiConsumer<Integer, DomDataValue>', 'dom_change_callback'),
             'ULDOMDataFormatCallback': ('java.util.function.Function<DomDataValue, String>', 'dom_format_callback'),
             'ULDOMDataSyncWalkCallback': ('java.util.function.Consumer<DomDataRecord>', 'dom_record_callback'),
             'ULDOMDataTaskCallback': ('java.util.function.Consumer<DomDocument>', 'dom_ready_callback'),
             'ULDOMDelegatedEventCallback': ('java.util.function.BiConsumer<DomEvent, DomElement>', 'dom_delegated_callback'),
             'ULDOMTriggersReadyCallback': ('java.util.function.Consumer<DomDocument>', 'dom_ready_callback')}

def cls(t):
    return 'Dom' + (t[2:] if t.startswith('ULJS') else t[5:])

def java(t):
    if t == 'ULColor': return 'DomColor'
    if t == 'const char*const*': return 'String[]'
    if t == 'const ULDOMNodeOrString*': return 'DomItem[]'
    if t == 'ULDOMRect': return 'DomRect'
    if t == 'const bool*': return 'Boolean'
    if t in callbacks: return callbacks[t][0]
    if t in handles: return cls(t)
    if t in enums: return 'int'
    if t in ('const char*', 'ULString'): return 'String'
    return primitive.get(t, (None, None))[0]

def jni(t):
    if t == 'ULColor': return 'jobject'
    if t == 'const char*const*': return 'jobjectArray'
    if t == 'const ULDOMNodeOrString*': return 'jobjectArray'
    if t == 'ULDOMRect': return 'jdoubleArray'
    if t == 'const bool*': return 'jint'
    if t in callbacks: return 'jobject'
    if t in handles: return 'jlong'
    if t in enums: return 'jint'
    if t in ('const char*', 'ULString'): return 'jstring'
    return primitive[t][1]

def parse_params(params):
    parsed = []
    for param in params.split(','):
        param = re.sub(r'\s+', ' ', param.strip())
        m = re.fullmatch(r'(.+?)[\s*]+(\w+)', param)
        if not m: return None
        name = m[2]
        typ = param[:param.rfind(name)].strip()
        typ = re.sub(r'\s*\*\s*', '*', typ)
        parsed.append((typ, name))
    return parsed

cpp = ['// Generated by scripts/generate-dom-bindings.py. Do not edit.',
       '#include <Ultralight/CAPI.h>',
       *['#include <Ultralight/CAPI/' + p.name + '>' for p in binding_headers],
       '#include <Ultralight/String.h>',
       '#include <memory>', '#include <stdexcept>', '#include <string>', '#include <cstring>',
       '#include "ujr/util/JniEntryGuard.hpp"', '#include "ujr/util/JniRef.hpp"',
       '#include "ujr/DOMCallbacks.hpp"',
       '#include "ujr/DOMItems.hpp"',
       '#include "ujr/DOMValues.hpp"',
       '#include "ujr/DOMJavaScript.hpp"',
       '#include "ujr/DOMJavaScriptBuffer.hpp"',
       '#include "ujr/DOMJavaScriptRuntime.hpp"',
       '#include "ujr/DOMJavaScriptAPI.hpp"',
       '#include "ujr/DOMJavaScriptClass.hpp"',
       'namespace {',
       'struct DomString { ULString value; ~DomString() { if (value) ulDestroyString(value); } };',
       'struct DomError { ULDOMError value{}; ~DomError() { if (value.message) ulDestroyString(value.message); } };',
       'jstring dom_string(const ujr::JniEnv& env, ULString value) {',
       '    DomString owned{value};',
       '    ultralight::String text(value ? ulStringGetData(value) : "", value ? ulStringGetLength(value) : 0);',
       '    return ujr::JniLocalRef<jstring>::from_utf16(env, text.utf16()).leak();', '}',
       'void dom_error(const ujr::JniEnv& env, const ULDOMError& error) {',
       '    if (error.code == kULDOMErrorCode_None) return;',
       '    auto clazz = env->FindClass("net/gamatron/ujr/api/dom/DomException");',
       '    ujr::JniException::throw_if_pending(env);',
       '    auto ctor = env->GetMethodID(clazz, "<init>", "(ILjava/lang/String;)V");',
       '    ujr::JniException::throw_if_pending(env);',
       '    ultralight::String text(error.message ? ulStringGetData(error.message) : "DOM operation failed",',
       '        error.message ? ulStringGetLength(error.message) : 20);',
       '    auto message = ujr::JniLocalRef<jstring>::from_utf16(env, text.utf16());',
       '    auto exception = env->NewObject(clazz, ctor, static_cast<jint>(error.code), message.get());',
       '    ujr::JniException::throw_if_pending(env);',
       '    env->Throw(static_cast<jthrowable>(exception));',
       '    env->DeleteLocalRef(exception); env->DeleteLocalRef(clazz);',
       '    ujr::JniException::throw_if_pending(env);', '}', '}', 'extern "C" {']
apis = {t: [] for t in handles}
impls = {t: [] for t in handles}
report = []
manual = {
    'ulViewGetDOMDocument', 'ulCreateDOMTriggers', 'ulViewAttachDOMTriggers', 'ulViewDetachDOMTriggers',
    'ulCreateDOMDataContext', 'ulCreateDOMDataTypeBuilder', 'ulViewAttachDOMDataContext', 'ulViewDetachDOMDataContext',
    'ulCreateDOMDataContextThreadSafe',
    'ulViewSetDOMTriggersInjectionFilter',
    'ulViewGetJSContext',
    'ulCreateJSAPI', 'ulViewAttachJSAPI', 'ulViewDetachJSAPI',
    'ulViewSetJSAPIInjectionFilter',
    'ulCreateJSClass',
}
generated = 0
adapters = set()
managed_helpers = {'ulJSErrorDetailsRelease'}

def emit(fn, owner, method, result, params, native_body, doc=None, any_thread=False):
    global generated, cpp
    if owner not in handles: return
    if fn not in exported_names: raise ValueError('Missing SDK declaration: ' + fn)
    adapters.add(fn)
    handle_types = {cls(t): t for t in handles}
    def wire(t):
        return {'void':'void','int':'jint','long':'jlong','boolean':'jboolean','double':'jdouble','String':'jstring','byte[]':'jbyteArray','DomJSValue[]':'jlongArray'}.get(t, 'jlong' if t in handle_types else 'jobjectArray' if t.endswith('[]') else 'jobject')
    declarations = ', '.join(t+' '+n for t,n in params)
    apis[owner].append('    /** Typed binding for {@code '+fn+'}.'+(' '+doc if doc else '')+' */\n    public abstract '+result+' '+method+'('+declarations+');')
    args = ['checkedHandle(this)']+['checkedHandle('+n+')' if t in handle_types else n+'_handles' if t == 'DomJSValue[]' else n for t,n in params]
    if any_thread: args[0] = 'handleForPosting()'
    raw_params = ['long handle']+[('long' if t in handle_types else 'long[]' if t == 'DomJSValue[]' else t)+' '+n for t,n in params]
    arrays = [n for t,n in params if t == 'DomJSValue[]']
    fences = ['this']+[n for t,n in params if t in handle_types]+[n+'_snapshot' for n in arrays]
    prelude = ''.join('        DomJSValue[] '+n+'_snapshot = java.util.Objects.requireNonNull('+n+').clone();\n' for n in arrays)
    setup = ''.join('long[] '+n+'_handles = new long['+n+'_snapshot.length]; for (int i = 0; i < '+n+'_handles.length; i++) '+n+'_handles[i] = checkedHandle('+n+'_snapshot[i]); ' for n in arrays)
    expression = 'native'+method[0].upper()+method[1:]+'('+', '.join(args)+')'
    if result in handle_types: expression = 'JNI'+result+'.wrap('+expression+')'
    if result == 'DomJSValue[]': expression = 'JNIDomJSValue.wrapValues('+expression+')'
    raw_result = 'long' if result in handle_types else 'long[]' if result == 'DomJSValue[]' else result
    impls[owner].append('    @Override public '+result+' '+method+'('+declarations+') {\n'+prelude+('        synchronized (operationLock()) {\n' if any_thread else '')+'        try { '+setup+('return ' if result != 'void' else '')+expression+'; }\n        finally { '+' '.join('java.lang.ref.Reference.reachabilityFence('+n+');' for n in fences)+' }\n'+('        }\n' if any_thread else '')+'    }\n    private static native '+raw_result+' native'+method[0].upper()+method[1:]+'('+', '.join(raw_params)+');')
    cpp.append('JNIEXPORT '+wire(result)+' JNICALL Java_net_gamatron_ujr_platform_jni_dom_JNI'+cls(owner)+'_native'+method[0].upper()+method[1:]+'(JNIEnv* raw, jclass, jlong handle'+''.join(', '+wire(t)+' '+n for t,n in params)+') {')
    cpp.append('    return ujr::jni_entry_guard(raw, [&](ujr::JniEnv env) -> '+wire(result)+' {')
    cpp.extend('        '+line for line in native_body.strip().splitlines())
    cpp += ['    }'+(', false' if any_thread else '')+');', '}']
    generated += 1

from dom_adapters import generate as generate_adapters
generate_adapters(emit)
from js_adapters import generate as generate_js_adapters
generate_js_adapters(emit)
from js_buffer_adapters import generate as generate_js_buffer_adapters
generate_js_buffer_adapters(emit)
from js_runtime_adapters import generate as generate_js_runtime_adapters
generate_js_runtime_adapters(emit)
from js_api_adapters import generate as generate_js_api_adapters
generate_js_api_adapters(emit)
from js_class_adapters import generate as generate_js_class_adapters
generate_js_class_adapters(emit)
seen = set()
for ret, fn, params_text in functions:
    if fn in seen: continue
    seen.add(fn)
    if fn in manual: continue
    if fn in managed_helpers: continue
    if fn in adapters: continue
    if fn in destructors.values(): continue
    params = parse_params(params_text)
    if not params or params[0][0] not in handles:
        report.append(fn + ': factory or callback adapter required')
        continue
    owner = params[0][0]
    length_strings = {name for (typ, name), (next_type, next_name) in zip(params, params[1:])
                      if typ == 'const char*' and next_type == 'size_t' and (next_name in ('length','len') or next_name.endswith('_length'))}
    prefix = 'ul' + owner[2:]
    if fn.startswith('ulCreate') and fn.endswith('Ref'):
        method = 'borrow' if fn.endswith('BorrowedRef') else 'retain'
    elif fn.startswith(prefix):
        suffix = fn[len(prefix):]
        method = suffix[0].lower() + suffix[1:]
        if fn == 'ulJSValueToString': method = 'toScriptString'
    elif owner == 'ULJSContext' and fn.startswith('ulCreateJS'):
        method = 'create' + fn[len('ulCreateJS'):]
    elif owner == 'ULJSValue' and fn.startswith(('ulJSObject', 'ulJSTypedArray', 'ulJSArrayBuffer')):
        suffix = re.sub(r'^ulJS(?:Object|TypedArray|ArrayBuffer)', '', fn)
        method = suffix[0].lower() + suffix[1:]
        if fn.startswith('ulJSTypedArray'): method = 'getTypedArrayLength'
        if fn.startswith('ulJSArrayBuffer'): method = 'getArrayBufferByteLength'
    else:
        report.append(fn + ': separate adapter required')
        continue
    if not java(ret):
        report.append(fn + ': unsupported return ' + ret)
        continue
    exposed = []
    call_args = ['reinterpret_cast<' + owner + '>(handle)']
    setup = []
    checked = False
    js_exception = False
    previous_string = None
    previous_items = None
    previous_string_array = None
    supported = True
    boolean_output = None
    has_callback = any(t in callbacks for t, _ in params)
    for typ, name in params[1:]:
        if has_callback and typ == 'void*' and name == 'user_data':
            call_args.append('callback_data.release()')
        elif has_callback and typ == 'void*' and name == 'holder_state':
            call_args.append('callback_data.release()')
        elif has_callback and typ == 'ULDOMDataAcquireCallback':
            call_args.append('dom_data_acquire')
        elif has_callback and typ == 'ULDOMDataReleaseCallback':
            call_args.append('nullptr')
        elif has_callback and typ == 'ULUserDataDestroyCallback':
            call_args.append('dom_destroy_callback')
        elif typ == 'ULJSValue*' and name == 'exception':
            js_exception = True
            setup.append('DomJSException exception;')
            call_args.append('&exception.value')
        elif typ == 'ULDOMError*':
            checked = True
            setup.append('DomError error;')
            call_args.append('&error.value')
        elif typ == 'bool*' and ret == 'bool' and boolean_output is None:
            boolean_output = 'boolean_value'
            setup.append('bool boolean_value = false;')
            call_args.append('&boolean_value')
        elif typ == 'size_t' and previous_string and (name in ('length','len') or name.endswith('_length')):
            call_args.append(previous_string + '.length()')
        elif typ == 'size_t' and previous_items and name == 'count':
            call_args.append(previous_items + '_data.values.size()')
        elif typ == 'size_t' and previous_string_array and (name == 'count' or name.endswith('_count')):
            call_args.append(previous_string_array + '_data.values.size()')
        elif not java(typ):
            supported = False
            break
        else:
            # Java keywords used by the SDK's C declarations.
            name = {'new': 'newValue', 'default': 'defaultValue'}.get(name, name)
            exposed.append((typ, name))
            if typ == 'ULColor':
                setup.append('auto ' + name + '_color = dom_color_from_java(env, ' + name + ');')
                call_args.append(name + '_color')
            elif typ == 'const char*const*':
                setup.append('DomStringArray ' + name + '_data(env, ' + name + ');')
                call_args.append(name + '_data.values.data()')
                previous_string_array = name
            elif typ == 'const ULDOMNodeOrString*':
                setup.append('DomItems ' + name + '_data(env, ' + name + ');')
                call_args.append(name + '_data.values.data()')
                previous_items = name
            elif typ == 'const bool*':
                setup.append('bool ' + name + '_value = ' + name + ' == 1;')
                call_args.append(name + ' < 0 ? nullptr : &' + name + '_value')
            elif typ in callbacks:
                nullable = typ in ('ULDOMDataChangeCallback', 'ULDOMDataFormatCallback', 'ULDOMDataActionCallback')
                setup.append('auto callback_data = '+(name+' ? ' if nullable else '')+'std::make_unique<DomCallback>(env.wrap_argument(' + name + ').require_non_null_argument("' + name + '").clone_as_global())'+(' : nullptr' if nullable else '')+';')
                call_args.append((name+' ? ' + callbacks[typ][1] + ' : nullptr') if nullable else callbacks[typ][1])
            elif typ == 'const char*':
                setup.append('auto ' + name + '_utf8 = ultralight::String(env.wrap_argument(' + name + ').require_non_null_argument("' + name + '").to_utf16()).utf8();')
                if name not in length_strings:
                    setup.append('if (' + name + '_utf8.length() && std::memchr(' + name + '_utf8.data(), 0, ' + name + '_utf8.length())) throw std::invalid_argument("Embedded NUL in ' + name + '");')
                call_args.append(name + '_utf8.data()')
                previous_string = name + '_utf8'
            elif typ == 'ULString':
                setup.append('auto ' + name + '_utf8 = ultralight::String(env.wrap_argument(' + name + ').require_non_null_argument("' + name + '").to_utf16()).utf8();')
                setup.append('DomString ' + name + '_string{ulCreateStringUTF8(' + name + '_utf8.data(), ' + name + '_utf8.length())};')
                call_args.append(name + '_string.value')
            elif typ in handles:
                call_args.append('reinterpret_cast<' + typ + '>(' + name + ')')
            else:
                if typ in ('size_t', 'uint32_t', 'uint64_t', 'unsigned int', 'unsigned', 'unsigned long long'):
                    setup.append('if (' + name + ' < 0' + (' || ' + name + ' > UINT32_MAX' if typ == 'uint32_t' else '') + ') throw std::invalid_argument("Invalid ' + name + '");')
                call_args.append('static_cast<' + typ + '>(' + name + ')')
    if not supported:
        report.append(fn + ': callback, array or output-struct adapter required')
        continue
    args_java = ', '.join(java(t) + ' ' + n for t, n in exposed)
    return_java = 'DomBooleanResult' if boolean_output else java(ret)
    api = '    /** Binding for {@code ' + fn + '}. */\n    public abstract ' + return_java + ' ' + method + '(' + args_java + ');'
    apis[owner].append(api)
    rawret = 'int' if boolean_output else 'double[]' if ret == 'ULDOMRect' else 'long' if ret in handles else java(ret)
    native_args = ['long handle'] + [('int' if t == 'const bool*' else 'long' if t in handles else java(t)) + ' ' + n for t, n in exposed]
    args = ['checkedHandle(this)'] + [n + ' == null ? -1 : ' + n + ' ? 1 : 0' if t == 'const bool*' else 'checkedHandle(' + n + ')' if t in handles else '('+n+' == null ? null : new DomActionCallback('+n+', bindingLifetime))' if t == 'ULDOMDataActionCallback' else 'java.util.Objects.requireNonNull(' + n + ')' if t in callbacks and t not in ('ULDOMDataChangeCallback', 'ULDOMDataFormatCallback') else n for t, n in exposed]
    expression = 'native' + method[0].upper() + method[1:] + '(' + ', '.join(args) + ')'
    prelude = ''
    after = ''
    if owner == 'ULDOMDataContext' and method == 'sync':
        prelude = 'checkedHandle(this); boolean outer = lifetime.enterSync(); try { '
        after = ' } finally { if (outer) lifetime.leaveSync(); }'
    elif owner == 'ULDOMDataContext' and method == 'acquirePublished':
        prelude = 'checkedHandle(this); lifetime.requireUnattached(); lifetime.publishedEpoch++; '
    if ret in handles:
        extra = ', scope' if ret == 'ULDOMDataRecord' else ''
        if ret in ('ULDOMDataContext', 'ULDOMDataBinding') and owner in ('ULDOMDataContext','ULDOMDataBinding'):
            extra = ', bindingLifetime' if ret == 'ULDOMDataBinding' and owner == 'ULDOMDataBinding' else ', lifetime'
            if ret == 'ULDOMDataContext': extra += ', ' + ('false' if owner == 'ULDOMDataBinding' or method == 'borrow' else 'true')
        elif ret == 'ULDOMDataTable':
            if owner == 'ULDOMDataBinding':
                extra = ', () -> !isClosed() && isAlive(), lifetime, true'
            elif owner == 'ULDOMDataContext':
                prelude = 'lifetime.requireUnattached(); long epoch = lifetime.publishedEpoch; '
                extra = ', () -> !isClosed() && lifetime.publishedEpoch == epoch, lifetime, false'
            elif owner == 'ULDOMDataTable':
                extra = ', scope, lifetime, staging'
                if method == 'getListRow':
                    prelude = 'long epoch = lifetime.stagingEpoch; '
                    extra = ', () -> scope.getAsBoolean() && (!staging || lifetime.stagingEpoch == epoch), lifetime, staging'
        expression = 'JNI' + cls(ret) + '.wrap(' + expression + extra + ')'
    elif ret == 'ULDOMRect': expression = 'DomRect.fromNative(' + expression + ')'
    if boolean_output: expression = 'DomBooleanResult.fromNative(' + expression + ')'
    body = prelude + ('return ' if ret != 'void' else '') + expression + ';' + after
    if fn == "ulDOMElementGetAttribute":
        # dom_string converts a null ULString to empty text. Only disambiguate empty results.
        body = ('\n            if (name.indexOf(0) >= 0) throw new IllegalArgumentException("Embedded NUL in name");'
                '\n            String value = ' + expression + ';'
                '\n            return value.isEmpty() && !hasAttribute(name) ? null : value;\n       ')
    fences = ['this'] + [n for t, n in exposed if t in handles or t == 'const ULDOMNodeOrString*']
    try_body = body if body.startswith('\n') else ' ' + body
    impls[owner].append('    @Override public ' + return_java + ' ' + method + '(' + args_java + ') {\n        try {' + try_body + ' }\n        finally { ' + ' '.join('java.lang.ref.Reference.reachabilityFence(' + n + ');' for n in fences) + ' }\n    }\n    private static native ' + rawret + ' native' + method[0].upper() + method[1:] + '(' + ', '.join(native_args) + ');')
    return_jni = 'jint' if boolean_output else jni(ret)
    cpp.append('JNIEXPORT ' + return_jni + ' JNICALL Java_net_gamatron_ujr_platform_jni_dom_JNI' + cls(owner) + '_native' + method[0].upper() + method[1:] + '(JNIEnv* raw, jclass, jlong handle' + ''.join(', ' + jni(t) + ' ' + n for t, n in exposed) + ') {')
    cpp.append('    ' + ('return ' if ret != 'void' else '') + 'ujr::jni_entry_guard(raw, [&](ujr::JniEnv env)' + (' -> ' + return_jni if ret != 'void' else '') + ' {')
    cpp.extend('        ' + s for s in setup)
    cpp.append('        ' + ('auto result = ' if ret != 'void' else '') + fn + '(' + ', '.join(call_args) + ');')
    if checked: cpp.append('        dom_error(env, error.value);')
    if js_exception:
        cleanup = 'ulDestroyJSValue(result);' if ret == 'ULJSValue' else 'ulDestroyString(result);' if ret == 'ULString' else ''
        cpp.append('        '+('dom_js_callback_failure(result);' if ret in ('ULJSValue', 'ULString') else 'ujr::CallbackFailure::rethrow();'))
        cpp.append('        if (exception.value) { '+cleanup+' dom_js_error(env, exception.value); }')
    if boolean_output: cpp.append('        return (result ? 1 : 0) | (' + boolean_output + ' ? 2 : 0);')
    elif ret == 'ULDOMRect':
        cpp += ['        jdouble coords[] = {result.x, result.y, result.width, result.height};',
                '        auto array = env->NewDoubleArray(4); ujr::JniException::throw_if_pending(env);',
                '        env->SetDoubleArrayRegion(array, 0, 4, coords); ujr::JniException::throw_if_pending(env);',
                '        return array;']
    elif ret == 'const char*':
        cpp += ['        if (!result) return nullptr;', '        return ujr::JniLocalRef<jstring>::from_utf16(env, ultralight::String(result).utf16()).leak();']
    elif ret == 'ULString':
        if owner in ('ULJSContext', 'ULJSValue'): cpp.append('        if (!result) return nullptr;')
        cpp.append('        return dom_string(env, result);')
    elif ret in handles: cpp.append('        return reinterpret_cast<jlong>(result);')
    elif ret != 'void': cpp.append('        return static_cast<' + jni(ret) + '>(result);')
    cpp += ['    });', '}']
    generated += 1

for typ in sorted(handles):
    name = cls(typ)
    scoped = typ in ('ULDOMDataRecord', 'ULDOMDataTable')
    description = 'Borrowed data table. Its owner and snapshot scope must remain valid.' if typ == 'ULDOMDataTable' else 'Borrowed callback handle.' if typ in ('ULDOMEvent','ULDOMDataRecord') else 'Program-lifetime schema descriptor.' if typ == 'ULDOMDataType' else 'Owning SDK 2.0 '+('JavaScript' if typ.startswith('ULJS') else 'DOM')+' handle. Close it when finished; navigation does not keep its page alive.'
    base = 'DomScopedObject' if scoped else 'DomObject'
    constructor = '(long handle, java.util.function.LongConsumer destroy'+(', java.util.function.BooleanSupplier scope' if scoped else '')+') { super(handle, destroy'+(', scope' if scoped else '')+'); }'
    write(CORE / (name + '.java'), 'package net.gamatron.ujr.api.dom;\n\n// Generated by scripts/generate-dom-bindings.py.\n/** ' + description + ' */\npublic abstract class ' + name + ' extends '+base+' {\n    protected ' + name + constructor+'\n' + '\n'.join(apis[typ]) + '\n}\n')
    if scoped:
        constructors = '    private JNI'+name+'(long handle, java.util.function.BooleanSupplier scope) { super(handle, ignored -> {}, scope); }\n    public static JNI'+name+' wrap(long handle, java.util.function.BooleanSupplier scope) { return handle == 0 ? null : new JNI'+name+'(handle, scope); }\n'
        if typ == 'ULDOMDataTable':
            constructors = '''    private final DomDataLifetime lifetime;
    private final boolean staging;
    private JNIDomDataTable(long handle, java.util.function.BooleanSupplier scope, DomDataLifetime lifetime, boolean staging) {
        super(handle, ignored -> {}, scope); this.lifetime = lifetime; this.staging = staging;
    }
    static JNIDomDataTable wrap(long handle, java.util.function.BooleanSupplier scope, DomDataLifetime lifetime, boolean staging) {
        return handle == 0 ? null : new JNIDomDataTable(handle, scope, lifetime, staging);
    }
'''
    else:
        constructors = '    private JNI'+name+'(long handle, boolean owning) { super(handle, owning ? JNI'+name+'::destroy : ignored -> {}); }\n    public static JNI'+name+' wrap(long handle) { return handle == 0 ? null : new JNI'+name+'(handle, true); }\n    static JNI'+name+' borrow(long handle) { return handle == 0 ? null : new JNI'+name+'(handle, false); }\n'
        if typ in ('ULJSContext', 'ULJSValue'):
            constructors += '    private java.util.function.BooleanSupplier callbackScope;\n    static JNI'+name+' borrowScoped(long handle, java.util.function.BooleanSupplier scope) {\n        var value = borrow(handle); if (value != null) value.callbackScope = scope; return value;\n    }\n    @Override protected void checkScope() { if (callbackScope != null && !callbackScope.getAsBoolean()) throw new IllegalStateException("JavaScript callback handle expired"); }\n'
        if typ == 'ULJSContext':
            constructors += '    private long handleForPosting() { return callbackScope == null ? checkedHandleForAnyThreadOperation() : checkedHandle(this); }\n'
        if typ == 'ULJSAPI':
            constructors += '    private long handleForPosting() { return checkedHandleForAnyThreadOperation(); }\n'
        if typ == 'ULJSProtectedInstance':
            constructors += '    @Override protected boolean permitsCloseFromAnyThread() { return true; }\n'
            impls[typ] = [method.replace('        try {', '        synchronized (operationLock()) {\n        try {', 1).replace('\n    }\n    private static native', '\n        }\n    }\n    private static native', 1) if 'synchronized (operationLock())' not in method else method for method in impls[typ]]
        if typ == 'ULJSPromiseResolver':
            constructors += '    private long handleForPosting() { return checkedHandleForAnyThreadOperation(); }\n    @Override protected boolean permitsCloseFromAnyThread() { return true; }\n'
            impls[typ] = [method.replace('        try {', '        synchronized (operationLock()) {\n        try {', 1).replace('\n    }\n    private static native', '\n        }\n    }\n    private static native', 1) if 'synchronized (operationLock())' not in method else method for method in impls[typ]]
        if typ == 'ULJSValue':
            constructors += '    long retainHandleForCallback() { try { return nativeRetain(checkedHandle(this)); } finally { java.lang.ref.Reference.reachabilityFence(this); } }\n'
            constructors += '''    public static DomJSOwnEntries wrapEntries(String[] names, long[] handles, long totalCount) {
        var values = wrapValues(handles);
        try { return new DomJSOwnEntries(names, values, totalCount); }
        catch (Throwable failure) { for (var value : values) if (value != null) value.close(); throw failure; }
    }
    static DomJSValue[] wrapValues(long[] handles) {
        if (handles == null) return null;
        DomJSValue[] values = null; int next = 0;
        try {
            values = new DomJSValue[handles.length];
            for (; next < handles.length; next++) values[next] = wrap(handles[next]);
            return values;
        } catch (Throwable failure) {
            for (int i = next; i < handles.length; i++) if (handles[i] != 0) destroy(handles[i]);
            for (int i = 0; i < next; i++) if (values[i] != null) values[i].close();
            throw failure;
        }
    }
'''
        if typ in ('ULDOMDataContext', 'ULDOMDataBinding'):
            constructors = '    private final DomDataLifetime lifetime;\n    private JNI'+name+'(long handle, DomDataLifetime lifetime) { super(handle, JNI'+name+'::destroy); this.lifetime = lifetime; }\n    public static JNI'+name+' wrap(long handle) { return wrap(handle, new DomDataLifetime()); }\n    static JNI'+name+' wrap(long handle, DomDataLifetime lifetime) { return handle == 0 ? null : new JNI'+name+'(handle, lifetime); }\n'
            if typ == 'ULDOMDataContext':
                constructors = '''    private final DomDataLifetime lifetime;
    private JNIDomDataContext(long handle, DomDataLifetime lifetime, boolean owning) {
        super(handle, value -> { synchronized(lifetime) { try { destroy(value); } finally { if (owning) lifetime.owners.decrementAndGet(); } } });
        this.lifetime = lifetime; if (owning) lifetime.owners.incrementAndGet();
    }
    public static JNIDomDataContext wrap(long handle) { return wrap(handle, new DomDataLifetime(), true); }
    public static JNIDomDataContext wrapThreadSafe(long handle) { return wrap(handle, new DomDataLifetime(true), true); }
    static JNIDomDataContext wrap(long handle, DomDataLifetime lifetime, boolean owning) { return handle == 0 ? null : new JNIDomDataContext(handle, lifetime, owning); }
'''
                constructors += '''    public Object lockForView() { return lifetime; }
    public Object attachmentForView(net.gamatron.ujr.platform.jni.impl.JNIUlView view) { return lifetime.attachment(view); }
    public boolean trackViewAttachment(net.gamatron.ujr.platform.jni.impl.JNIUlView view) { synchronized(lifetime) { checkedHandle(this); return lifetime.attach(view); } }
    public void trackViewDetachment(net.gamatron.ujr.platform.jni.impl.JNIUlView view) { synchronized(lifetime) { lifetime.detach(view); } }
'''
            else:
                constructors = '''    private final DomDataLifetime lifetime;
    private final DomBindingLifetime bindingLifetime;
    private JNIDomDataBinding(long handle, DomBindingLifetime bindingLifetime) {
        super(handle, value -> { synchronized(bindingLifetime.context) { destroy(value); } }); this.bindingLifetime = bindingLifetime;
        this.lifetime = bindingLifetime.context; bindingLifetime.add(this);
    }
    static JNIDomDataBinding wrap(long handle, DomDataLifetime lifetime) { return wrap(handle, new DomBindingLifetime(lifetime)); }
    static JNIDomDataBinding wrap(long handle, DomBindingLifetime lifetime) { return handle == 0 ? null : new JNIDomDataBinding(handle, lifetime); }
    DomDataLifetime contextLifetime() { return lifetime; }
'''
    if typ in ('ULDOMDataContext', 'ULDOMDataBinding', 'ULDOMDataTable'):
        constructors += '    @Override protected Object operationLock() { return lifetime; }\n'
        if typ != 'ULDOMDataTable':
            constructors += '    @Override protected boolean requiresOwnerThread() { return !lifetime.threadSafe; }\n'
        impls[typ] = [method.replace('try { ', 'try { return DomDataLocks.call(lifetime, binding, () -> { ', 1).replace(' }\n        finally', ' }); }\n        finally', 1)
                     if typ == 'ULDOMDataContext' and 'DomDataBinding binding' in method else
                     method.replace('try { ', 'try { synchronized(lifetime) { ', 1).replace(' }\n        finally', ' } }\n        finally', 1) for method in impls[typ]]
    elif typ == 'ULDOMDataType':
        constructors += '    @Override protected boolean requiresOwnerThread() { return false; }\n'
    write(JNI / ('JNI' + name + '.java'), 'package net.gamatron.ujr.platform.jni.dom;\n\nimport net.gamatron.ujr.api.dom.*;\n\n// Generated by scripts/generate-dom-bindings.py.\npublic final class JNI' + name + ' extends ' + name + ' {\n'+constructors+'    public long handleForView() { return checkedHandle(this); }\n    private static native void destroy(long handle);\n' + '\n'.join(impls[typ]) + '\n}\n')
    if destructors[typ]:
        cpp += ['JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_dom_JNI' + name + '_destroy(JNIEnv* raw, jclass, jlong handle) {',
                '    ujr::jni_entry_guard(raw, [&](const ujr::JniEnv&) { ' + destructors[typ] + '(reinterpret_cast<' + typ + '>(handle)); }'+(', false' if typ in ('ULJSPromiseResolver', 'ULJSProtectedInstance') else '')+');', '}']
    else:
        cpp += ['JNIEXPORT void JNICALL Java_net_gamatron_ujr_platform_jni_dom_JNI' + name + '_destroy(JNIEnv*, jclass, jlong) {}']
write(C, '\n'.join(cpp) + '\n}\n')
write(ROOT / 'docs/DOM_BINDING_COVERAGE.txt', 'Coverage scope: CAPI_DOM*.h, CAPI_JSValue.h, CAPI_JSBuffer.h, CAPI_JSRuntime.h, CAPI_JSAPI.h and CAPI_JSClass.h\nGenerated methods: ' + str(generated) + '\nHandwritten View adapters:\n' + '\n'.join(sorted(manual)) + '\nManaged output cleanup helpers:\n' + '\n'.join(sorted(managed_helpers)) + '\nDeclarations requiring additional adapters:\n' + ('\n'.join(sorted(report)) if report else '(none)') + '\n')
print('Generated', generated, 'methods on', len(handles), 'DOM/JavaScript handle types;', len(report), 'declarations need additional adapters.')
