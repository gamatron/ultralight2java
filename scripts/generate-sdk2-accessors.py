"""Generate the simple SDK 2 View/Renderer accessors across all Java/JNI layers."""
from pathlib import Path
import re
ROOT = Path(__file__).resolve().parent.parent
core = ROOT/'modules/core/src/main/java/net/gamatron/ujr'
backend = ROOT/'modules/platform-jni/src/main/java/net/gamatron/ujr/platform/jni/impl'
cpp_root = ROOT/'modules/platform-jni/src/main/c'

enums = {
    'UlColorScheme': ('ColorScheme', ['Auto', 'Light', 'Dark']),
    'UlClipboardReadPolicy': ('ClipboardReadPolicy', ['Deny', 'AllowForAppContent', 'Allow']),
    'UlRecycleMode': ('RecycleMode', ['Lightweight', 'Full']),
    'UlCodeDropMode': ('CodeDropMode', ['Nothing', 'Linked', 'All']),
    'UlMemoryProfile': ('MemoryProfile', ['Balanced', 'LowMemory', 'Performance']),
    'UlEffectQuality': ('EffectQuality', ['Low', 'Medium', 'High']),
    'UlDiagnosticsLevel': ('DiagnosticsLevel', ['Off', 'Warn', 'Strict', 'Auto']),
}
editor_header = (ROOT/'sdk/include/Ultralight/Editor.h').read_text(encoding='utf-8')
editor_body = re.search(r'enum class EditorCommand : uint8_t\s*\{(.*?)\};', editor_header, re.S)[1]
editor_body = re.sub(r'//[^\n]*', '', editor_body)
editor_commands = [entry.strip().split('=')[0].strip() for entry in editor_body.split(',') if entry.strip()]
enums['UlEditorCommand'] = ('EditorCommand', editor_commands)
for enum_name in ('EditableType', 'InputMode', 'EnterKeyHint'):
    body = re.search(r'enum class '+enum_name+r' : uint8_t\s*\{(.*?)\};', editor_header, re.S)[1]
    body = re.sub(r'//[^\n]*', '', body)
    enums['Ul'+enum_name] = (enum_name, [entry.strip().split('=')[0].strip() for entry in body.split(',') if entry.strip()])
def constant(name):
    return re.sub(r'(?<!^)(?=[A-Z])', '_', name).upper()
for name, (_, values) in enums.items():
    p = core/'api/config'/f'{name}.java'
    p.write_text('package net.gamatron.ujr.api.config;\n\n/** SDK 2 enum, in native declaration order. */\npublic enum '+name+' { '+', '.join(map(constant,values))+' }\n',encoding='utf-8',newline='\n')

# Java return, Java method, C++ method, parameter type/name pairs.
view = [
 ('boolean','executeEditingCommand','editor()->Execute',[('UlEditorCommand','command')]),
 ('boolean','canExecuteEditingCommand','editor()->CanExecute',[('UlEditorCommand','command')]),
 ('boolean','insertText','editor()->InsertText',[('String','text')]),
 ('boolean','commitComposition','editor()->CommitComposition',[('String','text')]),
 ('boolean','finishComposition','editor()->FinishComposition',[]),
 ('boolean','cancelComposition','editor()->CancelComposition',[]),
 ('boolean','hasComposition','editor()->HasComposition',[]),
 ('long','compositionCharacterCount','editor()->GetCompositionCharacterCount',[]),
 ('String','textInRange','editor()->GetTextInRange',[('long','start'),('long','end')]),
 ('boolean','replaceTextInRange','editor()->ReplaceTextInRange',[('long','start'),('long','end'),('String','text')]),
 ('long','displayId','display_id',[]), ('void','setDisplayId','set_display_id',[('long','id')]),
 ('boolean','isSettled','is_settled',[]),
 ('void','resize','Resize',[('long','width'),('long','height'),('double','scale')]),
 ('void','setVisible','set_visible',[('boolean','visible')]), ('boolean','isVisible','is_visible',[]),
 ('void','setMaxRenderFps','set_max_render_fps',[('long','fps')]), ('long','maxRenderFps','max_render_fps',[]),
 ('void','setPreferredColorScheme','set_preferred_color_scheme',[('UlColorScheme','scheme')]),
 ('UlColorScheme','preferredColorScheme','preferred_color_scheme',[]),
 ('void','setCompositorDebugInfoEnabled','set_compositor_debug_info_enabled',[('boolean','enabled')]),
 ('boolean','compositorDebugInfoEnabled','compositor_debug_info_enabled',[]),
 ('String','renderTreeAsString','RenderTreeAsString',[('int','flags')]),
 ('String','pageSource','PageSource',[]), ('String','dumpAsText','DumpAsText',[('boolean','childFrames')]),
 ('void','cancelDownload','CancelDownload',[('long','id')]),
 ('long','damageVerifyMismatches','damage_verify_mismatches',[]),
]
renderer = [
 ('void','refreshDisplay','RefreshDisplay',[('long','displayId'),('double','targetTimestamp')]),
 ('void','setDisplayRefreshRate','SetDisplayRefreshRate',[('long','displayId'),('double','rate')]),
 ('double','displayRefreshRate','display_refresh_rate',[('long','displayId')]),
 ('void','setDisplayUsesCustomClock','SetDisplayUsesCustomClock',[('long','displayId'),('boolean','enabled')]),
 ('boolean','displayUsesCustomClock','display_uses_custom_clock',[('long','displayId')]),
 ('String','getMemoryUsage','GetMemoryUsage',[]),
 ('void','setSystemColorScheme','set_system_color_scheme',[('UlColorScheme','scheme')]),
 ('UlColorScheme','systemColorScheme','system_color_scheme',[]),
 ('void','recycle','Recycle',[('UlRecycleMode','mode'),('UlCodeDropMode','code')]),
 ('void','collectNow','CollectNow',[('UlCodeDropMode','code'),('boolean','sync')]),
 ('boolean','beginRenderTrace','BeginRenderTrace',[('String','path'),('boolean','verbose')]),
 ('void','endRenderTrace','EndRenderTrace',[]), ('boolean','isRenderTraceActive','is_render_trace_active',[]),
 ('void','setMockScrollbarsEnabled','SetMockScrollbarsEnabled',[('boolean','enabled')]),
 ('void','setAllowAnySSLCertificate','SetAllowAnySSLCertificate',[('boolean','allow')]),
 ('String','getHeapDiagnostics','GetHeapDiagnostics',[]),
 ('String','dumpHeapSnapshot','DumpHeapSnapshot',[('String','path')]),
]

def full(t):
    return 'net.gamatron.ujr.api.config.'+t if t in enums else t
def native(t):
    return 'int' if t in enums else t
def jni(t):
    return {'void':'void','boolean':'jboolean','long':'jlong','int':'jint','double':'jdouble','String':'jstring'}[native(t)]
def put_section(path, body):
    text = path.read_text(encoding='utf-8')
    begin = '    // BEGIN GENERATED SDK 2 ACCESSORS'
    end = '    // END GENERATED SDK 2 ACCESSORS'
    section = begin+'\n'+body+'\n'+end
    if begin in text:
        text = text[:text.index(begin)]+section+text[text.index(end)+len(end):]
    else:
        i = text.rfind('}')
        text = text[:i]+section+'\n'+text[i:]
    path.write_text(text,encoding='utf-8',newline='\n')

cpp = ['// Generated by scripts/generate-sdk2-accessors.py.',
 '#include <Ultralight/Ultralight.h>', '#include <Ultralight/GCListener.h>',
 '#include <cmath>', '#include <stdexcept>',
 '#include "ujr/util/JniEntryGuard.hpp"', '#include "ujr/util/JniRef.hpp"',
 '#include "net_gamatron_ujr_platform_jni_impl_JNIUlView_native_access.hpp"',
 '#include "net_gamatron_ujr_platform_jni_impl_JNIUlRenderer_native_access.hpp"',
 '[[noreturn]] static void unavailable(JNIEnv* raw, const ujr::JniEnv& env) {',
 '    auto type = raw->FindClass("java/lang/UnsupportedOperationException");',
 '    ujr::JniException::throw_if_pending(env);',
 '    raw->ThrowNew(type, "This API requires an SDK edition with the corresponding feature enabled");',
 '    raw->DeleteLocalRef(type);',
 '    ujr::JniException::throw_if_pending(env);',
 '    throw std::logic_error("ThrowNew failed");', '}', 'extern "C" {']
for kind, entries in [('View',view),('Renderer',renderer)]:
    interface, facade, impl = [], [], []
    delegate = kind.lower()
    for ret, method, sdk_method, params in entries:
        declarations = ', '.join(full(t)+' '+n for t,n in params)
        names = ', '.join(n for _,n in params)
        prefix = 'return ' if ret != 'void' else ''
        docs = '    /** SDK 2 binding for {@code '+kind+'::'+sdk_method+'}. */\n'
        interface.append(docs+'    default '+full(ret)+' '+method+'('+declarations+') { throw new UnsupportedOperationException("SDK 2 accessor unsupported by provider"); }')
        facade.append(docs+'    public '+full(ret)+' '+method+'('+declarations+') { '+prefix+delegate+'.'+method+'('+names+'); }')
        raw_name = 'nativeSdk2'+method[0].upper()+method[1:]
        args = ', '.join('java.util.Objects.requireNonNull('+n+').ordinal()' if t in enums else n for t,n in params)
        expression = raw_name+'('+args+')'
        if ret in enums: expression = full(ret)+'.values()['+expression+']'
        impl.append('    @Override public '+full(ret)+' '+method+'('+declarations+') { validateNativeResource(); '+prefix+expression+'; }\n    private native '+native(ret)+' '+raw_name+'('+', '.join(native(t)+' '+n for t,n in params)+');')
        cpp.append('JNIEXPORT '+jni(ret)+' JNICALL Java_net_gamatron_ujr_platform_jni_impl_JNIUl'+kind+'_'+raw_name+'(JNIEnv* raw, jobject self'+''.join(', '+jni(t)+' '+n for t,n in params)+') {')
        cpp.append('    '+prefix+'ujr::jni_entry_guard(raw, [&](auto env)'+(' -> '+jni(ret) if ret!='void' else '')+' {')
        feature = ('GC_LISTENER' if method in ('recycle','collectNow') else
                   'RENDER_TRACE' if method in ('beginRenderTrace','endRenderTrace','isRenderTraceActive') else
                   'TESTING' if method in ('setMockScrollbarsEnabled','setAllowAnySSLCertificate','getHeapDiagnostics','dumpHeapSnapshot','renderTreeAsString','pageSource','dumpAsText','damageVerifyMismatches') else None)
        if feature: cpp.append('#if UL_HAS('+feature+')')
        cpp.append('        auto* object = reinterpret_cast<ultralight::'+kind+'*>(ujr::native_access::JNIUl'+kind+'::HANDLE.get(env, self));')
        sdk_args = []
        for t,n in params:
            if t == 'String':
                cpp.append('        auto '+n+'_text = ultralight::String(env.wrap_argument('+n+').require_non_null_argument("'+n+'").to_utf16());')
                if sdk_method == 'BeginRenderTrace':
                    cpp.append('        auto '+n+'_utf8 = '+n+'_text.utf8();')
                    sdk_args.append(n+'_utf8.data()')
                else: sdk_args.append(n+'_text')
            elif t in enums:
                cpp.append('        if ('+n+' < 0 || '+n+' >= '+str(len(enums[t][1]))+') throw std::invalid_argument("Invalid '+n+'");')
                sdk_args.append('static_cast<ultralight::'+enums[t][0]+'>( '+n+' )')
            elif t == 'long':
                typ = 'uint32_t'
                cpp.append('        if ('+n+(' <= 0' if n in ('width','height') else ' < 0')+(' || '+n+' > UINT32_MAX' if typ=='uint32_t' else '')+') throw std::invalid_argument("Invalid '+n+'");')
                sdk_args.append('static_cast<'+typ+'>('+n+')')
            elif t == 'double':
                cpp.append('        if (!std::isfinite('+n+')'+(' || '+n+' <= 0' if n in ('scale','rate') else '')+') throw std::invalid_argument("Invalid '+n+'");')
                sdk_args.append(n)
            else: sdk_args.append(n)
        expression = 'object->'+sdk_method+'('+', '.join(sdk_args)+')'
        if ret=='String':
            cpp.append('        return ujr::JniLocalRef<jstring>::from_utf16(env, '+expression+'.utf16()).leak();')
        elif ret=='void': cpp.append('        '+expression+';')
        else: cpp.append('        return static_cast<'+jni(ret)+'>( '+expression+' );')
        if feature:
            cpp.append('#else')
            cpp.append('        (void)self; '+''.join('(void)'+n+'; ' for _,n in params))
            if method == 'recycle':
                cpp.append('        if (mode < 0 || mode > 1 || code < 0 || code > 2) throw std::invalid_argument("Invalid recycle mode");')
                cpp.append('        if (code != 0) unavailable(raw, env);')
                cpp.append('        auto* object = reinterpret_cast<ultralight::Renderer*>(ujr::native_access::JNIUlRenderer::HANDLE.get(env, self));')
                cpp.append('        object->Recycle(static_cast<ultralight::RecycleMode>(mode));')
            else: cpp.append('        unavailable(raw, env);')
            cpp.append('#endif')
        cpp += ['    });','}']
    put_section(core/'core/platform/abstraction'/('Ul'+kind+'.java'),'\n'.join(interface))
    put_section(core/'api'/('Ultralight'+kind+'.java'),'\n'.join(facade))
    put_section(backend/('JNIUl'+kind+'.java'),'\n'.join(impl))
cpp.append('}')
(cpp_root/'src/SDK2.cpp').write_text('\n'.join(cpp)+'\n',encoding='utf-8',newline='\n')
print('Generated',len(view)+len(renderer),'SDK 2 accessors.')
