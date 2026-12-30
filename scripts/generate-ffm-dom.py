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
layouts = dict(boolean='JAVA_BOOLEAN', int='JAVA_INT', long='JAVA_LONG', double='JAVA_DOUBLE',
               void='null', MemorySegment='ADDRESS')
custom = dict(getAttribute='Attributes.get(this, name)', getAttributeUTF8='Attributes.attribute(this, name)',
              setStylePropertyColor='Colors.style(handle(), name, color, important)',
              setStylePropertyColorByID='Colors.style(handle(), property_id, color, important)',
              getTextContentUTF8='Attributes.text(this)',
              getValidity='DomSupport.validity(handle())', getClientRects='DomSupport.rects(handle())')


def body(fn, ret, method, params, adapter, bindings):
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
    args = []
    signature = []
    owns_strings = False
    exact = False

    def arg(expr, carrier='MemorySegment'):
        # A conditional in a signature-polymorphic invocation otherwise has carrier Object.
        if " ? " in expr:
            expr = f"({carrier}) ({expr})"
        args.append(expr)
        signature.append(layouts[carrier])

    if method == 'getBoundingClientRect':
        rect = {'ulDOMElementGetBoundingClientRect': 'ELEMENT_RECT', 'ulDOMRangeGetBoundingClientRect': 'RANGE_RECT'}[fn]
        expr = f'DomSupport.rect(DomSupport.{rect}, handle())'
    elif method == 'getErrorDetails':
        expr = 'DomSupport.details(handle())'
    elif method in custom:
        expr = custom[method]
    else:
        call = re.search(r'\b' + fn + r'\((.*)\);', calls).group(1)
        if fn in ('ulDOMInternStyleProperty', 'ulDOMReportCallbackException'):
            setup.append('handle();')
        else:
            arg('handle()')
        for field in filter(None, params.split(', ')):
            typ, name = field.split()
            if typ == 'DomItem[]':
                fences.append(name)
                arg('DomSupport.items(arena, items)')
                arg('(long) items.length', 'long')
            elif typ == 'DomJSValue[]':
                fences.append(name)
                setup.append(f'var values = {name}.length == 0 ? NULL : arena.allocate(ADDRESS, {name}.length);')
                setup.append(f'for (int i = 0; i < {name}.length; i++)')
                setup.append(f'    values.setAtIndex(ADDRESS, i, ((FfmDomJSValue) {name}[i]).handle());')
                arg('values')
                arg(f'(long) {name}.length', 'long')
            elif typ == 'String' and name + '_string.value' in call:
                owns_strings = True
                arg(f'string(arena, {name})')
            elif typ == 'String':
                if name + '_utf8.length()' in call:
                    setup.append(f'var encoded = arena.allocateFrom({name});')
                    arg('encoded')
                    arg('encoded.byteSize() - 1', 'long')
                else:
                    prefix = 'message == null ? NULL : ' if method == 'reportCallbackException' and name == 'message' else ''
                    arg(prefix + f'cString(arena, {name})')
            elif typ == 'Boolean':
                arg(f'{name} == null ? NULL : arena.allocateFrom(JAVA_BYTE, (byte) ({name} ? 1 : 0))')
            elif typ.startswith('Dom'):
                fences.append(name)
                arg(f'{name} == null ? NULL : ((Ffm{typ}) {name}).handle()')
            else:
                if re.search(r'static_cast<(size_t|unsigned int)>\(' + name + r'\)', call):
                    setup.append(f'if ({name} < 0) throw new IllegalArgumentException("Invalid {name}");')
                arg(name, typ)
        if ret in ('DomBooleanResult', 'DomIntResult'):
            layout = 'JAVA_INT' if ret == 'DomIntResult' else 'JAVA_BOOLEAN'
            setup.append(f'var output = arena.allocate({layout});')
            arg('output')
        if method == 'toNumber':
            setup.append('var output = arena.allocate(JAVA_DOUBLE);')
            arg('output')
        if '&exception.value' in call:
            slot = 'arena.allocate(ADDRESS)' if owns_strings else 'arena.status()'
            setup.append(f'var exception = {slot};')
            arg('exception')
        if '&error.value' in call:
            setup.append('var error = arena.status();')
            arg('error')
        assert len(args) == len(call.split(', ')), (fn, call, args)
        exact = True
        carrier = ret if ret in layouts else ('boolean' if 'output' in args else 'MemorySegment')
        field = re.sub(r'(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])', '_', fn[2:]).upper()
        descriptor = ', '.join([layouts[carrier]] + signature)
        declaration = f'    private static final MethodHandle {field} = bind("{fn}", {descriptor});'
        if field in bindings and bindings[field] != declaration:
            raise ValueError(f'Inconsistent signature for {fn}')
        bindings[field] = declaration
        cast = '' if carrier == 'void' else f'({carrier}) '
        expr = f'{cast}{field}.invokeExact({", ".join(args)})'
        if 'error' in args:
            setup.extend([('var result = ' if ret != 'void' else '') + expr + ';', 'DomSupport.check(error);'])
            expr = 'result' if ret != 'void' else ''
        if 'exception' in args:
            cleanup = {'String': 'destroyString(result);',
                       'DomJSValue': 'FfmDomJSValue.destroy(result.address());'}.get(ret)
            setup.extend(['var result = ' + expr + ';', 'var thrown = exception.get(ADDRESS, 0);',
                          'if (thrown.address() != 0) {'])
            if cleanup:
                setup.append('    if (result.address() != 0) ' + cleanup)
            setup.extend(['    throw DomSupport.scriptError(thrown);', '}'])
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
    scope = ''
    if any('arena' in line for line in setup):
        # Owning ULString temporaries must be destroyed by an Arena.
        allocator = 'Arena.ofConfined()' if owns_strings else 'Scratch.acquire()'
        scope = f' (var arena = {allocator})'
    handler = ['} catch (Throwable t) {', '    throw failure(t);'] if exact else []
    return (['try' + scope + ' {'] + ['    ' + line for line in setup] + handler + ['} finally {']
            + ['    Reference.reachabilityFence(' + obj + ');' for obj in fences] + ['}'])


for kind in types:
    name = 'Dom' + kind
    native = kind if kind.startswith('JS') else 'DOM' + kind
    source = (api / (name + '.java')).read_text(encoding='utf8')
    code = f'''package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.lang.ref.Reference;
import net.gamatron.ujr.api.dom.*;

import static java.lang.foreign.ValueLayout.*;
import static net.gamatron.ujr.platform.ffm.Native.*;

// Generated by scripts/generate-ffm-dom.py.
final class Ffm{name} extends {name} {{
    private static final MethodHandle DESTROY = bind("ulDestroy{native}", null, ADDRESS);
@@HANDLES@@
    private final MemorySegment pointer;

    static Ffm{name} wrap(MemorySegment value) {{
        return value.address() == 0 ? null : new Ffm{name}(value);
    }}

    private Ffm{name}(MemorySegment value) {{
        super(value.address(), Ffm{name}::destroy);
        pointer = value;
    }}

    static void destroy(long address) {{
        try {{
            DESTROY.invokeExact(MemorySegment.ofAddress(address));
        }} catch (Throwable t) {{
            throw failure(t);
        }}
    }}

    MemorySegment handle() {{
        checkedHandle(this);
        return pointer;
    }}
'''
    bindings = {}
    for adapter, fn, ret, method, params in re.findall(r'(Typed binding|Binding) for \{@code (\w+)}.*?\n    public abstract (\S+) (\w+)\((.*)\);', source):
        code += f'\n    @Override public {ret} {method}({params}) {{\n'
        code += ''.join('        ' + line + '\n' for line in body(fn, ret, method, params, adapter == 'Typed binding', bindings)) + '    }\n'
    code = code.replace('@@HANDLES@@', '\n'.join(bindings.values()) + '\n')
    (out / ('Ffm' + name + '.java')).write_text(code + '}\n', encoding='utf8', newline='\n')
