# SDK 2 raw JavaScriptCore extensions

These APIs belong to `JSContext`, `JSObject` and `JSValue`. They work in standalone
`JSGlobalContext`s and contexts locked from a View. They are separate from the
owning page/DOM API: do not mix raw JS values with DomJSValue handles.

## Values, errors and promises

`isFunctionObject()` recognizes actual functions, including native callback
functions. A callable Proxy returns false; `JSObject.isFunction()` tests callability.
`getErrorDetails()` copies the category, message, script URL, 1-based source
positions and stack. Missing strings are null and unknown positions are zero.
Thrown strings are valid inputs: the SDK reports ERROR and the string as message.
Copied details survive value closure. All SDK-returned strings are released.
`makeTypedError(type, message)` supports the six SDK categories and a null message.

`getPromiseStatus()` returns PENDING/FULFILLED/REJECTED, or null for non-Promises.
`getPromiseResult()` returns an owning value (close it), or null for non-Promises;
pending results are undefined. Inspection schedules no reactions.
`markPromiseAsHandled()` suppresses subsequent unhandled rejection reports.

## Objects and buffers

`getProperties(names)` returns owning values in input order, including undefined
for absent properties. Close every returned value. `setProperties(names, values,
attributes)` writes in order; earlier writes survive a later setter exception.
`makeObjectWithProperties(names, values)` creates an initialized object.
Input arrays are copied before JNI validation. All values must belong to the same
context group, and closed/foreign values are rejected before calling the SDK.
UTF-8 name APIs reject embedded NUL; Unicode is converted through real UTF-8,
not JNI modified UTF-8. Existing single-property JSString APIs still support NUL.

`getOwnEntries(start, capacity)` returns a closable enumeration window with copied
names, owning values and the total own enumerable string-keyed property count.
Capacity zero queries the count. Starts beyond the end return an empty window.
Each call re-enumerates: getters may mutate later windows. Getters' exceptions
propagate. Closing the window closes its values. SDK strings and temporary value
protections use native RAII; successfully wrapped values have normal JNI collectors.

`defineProperty` creates an own data property without invoking inherited setters;
null means undefined. `defineAccessor` requires a getter or setter and ignores
READ_ONLY as specified by the SDK. Attributes map through JNI object identity.
`freeze()` follows Object.freeze. A later ordinary assignment can fail silently;
JavaScript strict-mode assignment throws. `setExternalMemoryHint(bytes)` replaces
the hint (zero clears it), rejects negative sizes and returns false for objects
without a native JSClass. This influences GC scheduling, not exact accounting.

`detachArrayBuffer()` releases detachable backing storage and gives byteLength 0.
`isArrayBufferDetached()` is false for other objects. Detachment of SharedArrayBuffer,
WebAssembly memory or storage exposed through raw bytes-pointer APIs is rejected
by the SDK with a JavaScript exception. This binding does not expose borrowed bytes
pointers through these new methods.

## Native functions and callback lifetime

`makeFunctionWithData(name, callback)` makes a real Function that supports bind,
call and apply. Capture user data in the Java callback. The SDK retains the callback
and copied name independently of the Java function wrapper. Its native finalizer
releases JNI references exactly once when JavaScript collects the function or its
context group is destroyed. No Java user finalizer is called while the group lock
is held, and the finalizer makes no JSC calls.

Callback arguments, context and result use the existing raw wrapper ownership
contract. The returned result must remain open and belong to the same context group.
Lifecycle teardown is protected during the callback. JavaScriptValueException
preserves the exact JS value within the same context group. A foreign-group thrown
value becomes a local TypeError rather than passing an invalid pointer to the SDK.
Other Java exceptions become JS Error objects with
Throwable.toString() as their Unicode message. No C++ exception crosses the SDK
callback boundary. Runtime.close() releases remaining native wrappers and groups.

## Extended native classes and SDK beta compatibility

Raw `JSClassBuilder` classes now use SDK 2's version-1000 callback ABI, including
`JSClassGetPrivate` and `JSClassSetPrivate` for internal metadata. These slots are
not public Java pointer setters. Static properties use copied Unicode names;
class attributes and property attributes use their separate converters.
Callbacks run inside protected scopes, and returned/thrown values must belong to
the calling context group. Finalizer failures enter the original Java exception
queue without unwinding through SDK code.

SDK **2.0.0-beta.2** has an ABI defect on both Windows x64 and Linux x64: static
functions copied to an automatic prototype are called with the legacy six
arguments, although the table contains an eight-argument Ex callback. Classes
with `NO_AUTOMATIC_PROTOTYPE` receive the correct Ex ABI. The standalone diagnostic
is `probes/sdk2-class-static-function-abi.cpp`; it uses the SDK alone, without JNI.
Evidence: `build/sdk2-class-native-probe-runtime.log`,
`build/sdk2-class-native-probe-noauto-runtime.log` and
`build/sdk2-class-native-linux-probe.log`.

For this pinned beta, the binding puts a legacy thunk in automatic-prototype
static-function tables and keeps the Ex callback for direct static functions.
After object/global-context creation, it records the SDK-created function
identities with their class and method name. The SDK installs prototypes after
`initializeEx`, so registration occurs after creation returns. This preserves
SDK prototype placement, inheritance and function identity. The identity map
retains no JS values or contexts. SDK classes and Java callback metadata are
retained in the owner runtime's arena until all groups are destroyed; Java class
wrapper closure therefore cannot invalidate saved methods. Runtime teardown
clears the identity map, releases class references and deletes JNI callbacks,
even when a user finalizer throws. This trades per-class retention until runtime
close for safe callback lifetime. Recheck the SDK-only diagnostic and this thunk
when upgrading beyond beta.2. macOS runtime behavior is not verified here.

## Linux initialization order

SDK 2 beta.2 Linux crashes inside WebCore if the first renderer is created after
standalone JavaScriptCore initialized a context/group. The same sequence crashes
without JNI (`probes/sdk2-jsc-before-renderer.cpp`,
`build/sdk2-jsc-before-renderer-native-linux.log`). Closing the raw context first
does not avoid it. The JNI binding rejects that sequence with
`IllegalStateException`, before entering the SDK renderer constructor.

If an application needs both a renderer and standalone raw contexts, configure
platform services and create the renderer first. Raw-only applications still need
no renderer. The rule applies across environment close/reactivation in the same
process; closing Java wrappers does not reset SDK initialization. The Linux guard
has its own fixture/JVM, because it deliberately exercises that process state.
Renderer-first operation and raw-only examples are verified separately.

## Header audit scope

The SDK1.4-to-SDK2 header diff adds 19 JS_EXPORT functions: 17 typed public
bindings and 2 internal class metadata helpers. All 19 have an explicit mapping
in RAW_JAVASCRIPT_BINDING_COVERAGE.txt. This is not a claim that all native pointer
APIs are exposed verbatim in Java. BigInt classification was already migrated.
The owning page/DOM class API remains a separate family.

## Verification

The existing JSContextLockTest exercises actual page-context execution, Unicode,
function-vs-callable-Proxy distinction, all typed errors, source details, all three
Promise states, detachable buffers, own-entry windows and count-only queries,
attribute filtering, inherited setters, exact JS callback exceptions, Java callback
messages, protected teardown, partial writes and rejection of foreign context groups.
A weak-reference oracle proves script retains callback data after Java wrappers
close and SDK context-group destruction releases its JNI reference.
The existing JavaScript example includes a standalone SDK 2 raw function/bulk/error
round trip and keeps the owning page/DOM example.

The raw class fixture also proves inherited static functions, calls directly from
the prototype, automatic and direct static functions, Unicode method names,
static getter/setter behavior, inherited global classes, saved methods after
wrapper closure, protected teardown and release of callback references. A
separate test throws from a finalizer and then activates a fresh runtime.
