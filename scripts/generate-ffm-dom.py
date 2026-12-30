"""Generate page DOM downcalls from core declarations and the checked-in SDK call sites.

Run after generate-dom-bindings.py. No C++ input or Python required at build/runtime.
"""
import re
from pathlib import Path

root = Path(__file__).resolve().parents[1]
api = root / 'modules/core/src/main/java/net/gamatron/ujr/api/dom'
out = root / 'modules/platform-ffm/src/main/java/net/gamatron/ujr/platform/ffm'
calls = (root / 'modules/platform-jni/src/main/c/src/DOM.cpp').read_text(encoding='utf8')
types = 'Document Element ElementList StringList Node NodeList Fragment Window Range Selection JSContext JSValue'.split()
scalar = dict(boolean='bool', int='integer', long='size', double='number', void='run')
custom = dict(getAttribute='Attributes.get(this, name)', getAttributeUTF8='Attributes.attribute(this, name)',
              setStylePropertyColor='Colors.style(handle(), name, color, important)',
              setStylePropertyColorByID='Colors.style(handle(), property_id, color, important)',
              getTextContentUTF8='Attributes.text(this)', getBoundingClientRect='DomSupport.rect("{}", handle())',
              getValidity='DomSupport.validity(handle())', getClientRects='DomSupport.rects(handle())')


def body(fn, ret, method, params, adapter):
    # Complex adapters have handwritten C++ bodies. Only expose explicitly mapped signatures.
    if adapter and method not in custom and method not in (
            'getAttributeUTF8', 'getTextContentUTF8', 'internStyleProperty', 'reportCallbackException',
            'compareBoundaryPoints', 'asElement', 'call', 'toNumber', 'createArray', 'getErrorDetails',
            'isArrayBuffer', 'getTypedArrayType', 'setExternalMemoryHint'):
        return ['throw new UnsupportedOperationException("FFM does not implement ' + fn + '");']
    if method in ('getAttribute', 'getAttributeUTF8', 'getTextContentUTF8'):
        return ['return ' + custom[method] + ';']
    if ret == 'DomEventListener':
        return ['throw new UnsupportedOperationException("FFM does not implement ' + fn + '");']
    fences = ['this']
    setup = []
    args = ['handle()']
    if method == 'getErrorDetails':
        expr = 'DomSupport.details(handle())'
    elif method in custom:
        expr = custom[method].format(fn)
    else:
        call = re.search(r'\b' + fn + r'\((.*)\);', calls).group(1)
        if fn in ('ulDOMInternStyleProperty', 'ulDOMReportCallbackException'):
            args = []
            setup.append('handle();')
        for field in filter(None, params.split(', ')):
            typ, name = field.split()
            if typ == 'DomItem[]':
                fences.append(name)
                args.extend(['DomSupport.items(arena, items)', '(long) items.length'])
            elif typ == 'DomJSValue[]':
                fences.append(name)
                setup.append(f'var values = arena.allocate(ADDRESS, {name}.length);')
                setup.append(f'for (int i = 0; i < {name}.length; i++)')
                setup.append(f'    values.setAtIndex(ADDRESS, i, ((FfmDomJSValue) {name}[i]).handle());')
                args.extend(['values', f'(long) {name}.length'])
            elif typ == 'String' and name + '_string.value' in call:
                args.append(f'string(arena, {name})')
            elif typ == 'String':
                if name + '_utf8.length()' in call:
                    setup.append(f'var encoded = arena.allocateFrom({name});')
                    args.extend(['encoded', 'encoded.byteSize() - 1'])
                else:
                    prefix = 'message == null ? NULL : ' if method == 'reportCallbackException' and name == 'message' else ''
                    args.append(prefix + f'cString(arena, {name})')
            elif typ == 'Boolean':
                args.append(f'{name} == null ? NULL : arena.allocateFrom(JAVA_BYTE, (byte) ({name} ? 1 : 0))')
            elif typ.startswith('Dom'):
                fences.append(name)
                args.append(f'MemorySegment.ofAddress(checkedHandle((Ffm{typ}) {name}))')
            else:
                if re.search(r'static_cast<(size_t|unsigned int)>\(' + name + r'\)', call):
                    setup.append(f'if ({name} < 0) throw new IllegalArgumentException("Invalid {name}");')
                args.append(name)
        if ret in ('DomBooleanResult', 'DomIntResult'):
            layout = 'JAVA_INT' if ret == 'DomIntResult' else 'JAVA_BOOLEAN'
            setup.append(f'var output = arena.allocate({layout});')
            args.append('output')
        if method == 'toNumber':
            setup.append('var output = arena.allocate(JAVA_DOUBLE);')
            args.append('output')
        if '&exception.value' in call:
            setup.append('var exception = arena.allocate(ADDRESS);')
            args.append('exception')
        if '&error.value' in call:
            setup.append('var error = arena.allocate(16, 8);')
            args.append('error')
        assert len(args) == len(call.split(', ')), (fn, call, args)
        func = scalar.get(ret, 'bool' if 'output' in args else 'ptr')
        expr = f'{func}("{fn}", {", ".join(args)})'
        if 'error' in args:
            setup.extend([('var result = ' if ret != 'void' else '') + expr + ';', 'DomSupport.check(error);'])
            expr = 'result' if ret != 'void' else ''
        if 'exception' in args:
            destroy = {'String': 'ulDestroyString', 'DomJSValue': 'ulDestroyJSValue'}.get(ret)
            cleanup = f'run("{destroy}", result); ' if destroy else ''
            setup.extend(['var result = ' + expr + ';', 'if (exception.get(ADDRESS, 0).address() != 0) {',
                          '    ' + cleanup + 'throw DomSupport.scriptError(exception.get(ADDRESS, 0));', '}'])
            expr = 'result'
        if method == 'toNumber':
            expr = 'result ? output.get(JAVA_DOUBLE, 0) : null'
        elif 'output' in args:
            expr = f'new {ret}({expr}, output.get({layout}, 0))'
        elif ret == 'String':
            expr = f'owned({expr})'
            if 'exception' in args:
                expr = 'result.address() == 0 ? null : ' + expr
        elif ret.startswith('Dom'):
            expr = f'Ffm{ret}.wrap({expr})'
    if expr:
        setup.append(('return ' if ret != 'void' else '') + expr + ';')
    scope = ' (var arena = Arena.ofConfined())' if 'arena' in str(setup) else ''
    return (['try' + scope + ' {'] + ['    ' + line for line in setup] + ['} finally {']
            + ['    Reference.reachabilityFence(' + obj + ');' for obj in fences] + ['}'])


for kind in types:
    name = 'Dom' + kind
    native = kind if kind.startswith('JS') else 'DOM' + kind
    source = (api / (name + '.java')).read_text(encoding='utf8')
    code = f'''package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.*;
import java.lang.ref.Reference;
import net.gamatron.ujr.api.dom.*;

import static java.lang.foreign.ValueLayout.*;
import static net.gamatron.ujr.platform.ffm.Native.*;

// Generated by scripts/generate-ffm-dom.py.
final class Ffm{name} extends {name} {{
    static Ffm{name} wrap(MemorySegment value) {{
        return value.address() == 0 ? null : new Ffm{name}(value.address());
    }}

    private Ffm{name}(long value) {{
        super(value, address -> run("ulDestroy{native}", MemorySegment.ofAddress(address)));
    }}

    MemorySegment handle() {{ return MemorySegment.ofAddress(checkedHandle(this)); }}
'''
    for adapter, fn, ret, method, params in re.findall(r'(Typed binding|Binding) for \{@code (\w+)}.*?\n    public abstract (\S+) (\w+)\((.*)\);', source):
        code += f'\n    @Override public {ret} {method}({params}) {{\n'
        code += ''.join('        ' + line + '\n' for line in body(fn, ret, method, params, adapter == 'Typed binding')) + '    }\n'
    (out / ('Ffm' + name + '.java')).write_text(code + '}\n', encoding='utf8', newline='\n')
