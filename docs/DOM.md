# Native DOM with SDK 2

## Page JavaScript and DOM interoperability

`view.jsContext()` and `document.getJSContext()` return owning `DomJSContext` handles, or null when page scripting is disabled. These SDK 2 handles are distinct from the existing raw JavaScriptCore API. They belong to their acquiring renderer thread and do not keep a page alive. Close every returned context/value/element, including property reads and function results. After navigation, `isAlive()` is false and operations return the SDK's unavailable result (null/false); fetch a fresh context for the new page.

```java
try (var context = view.jsContext();
     var document = view.domDocument();
     var element = document.getElementById("message");
     var value = element.getJSValue(context);
     var nativeElement = value.asElement()) {
    nativeElement.setTextContent("Java → DOM → JavaScript 🐎");
    try (var result = context.evaluate("document.getElementById('message').textContent", "example.js")) {
        System.out.println(result.toScriptString());
    }
}
```

An element must belong to the context's page/frame; incompatible conversions return null. `asElement()` returns null for non-elements. Context factories create primitives, strings, JSON values, arrays and objects. Value methods read/write properties, convert values and call functions through `call(thisValue, arguments)`; pass null for the default receiver and an empty array for no arguments. Returned array/property handles are independently owned. Java strings preserve Unicode and embedded NUL; C-string names and source URLs reject embedded NUL.

JavaScript exceptions become `DomJSException` with copied error type, message, source URL, line, column and script stack. Those details survive navigation. `toNumber()` returns a boxed Double or null when unavailable; `toBoolean()` preserves success separately from the converted value. Script conversion can invoke user code and throw. `toScriptString()` is explicit so Java logging does not accidentally run page code.

Run the existing JavaScript example with the SDK 2 page mode:

```powershell
./scripts/build.ps1 ':examples:ultralight-java-example-javascript:pageScriptExample'
```

Its default `run` task still demonstrates standalone JavaScriptCore custom classes. The page mode checks DOM conversion, Unicode, function arguments, shared binary data, a native namespace and an SDK-native Counter class with teardown. `DOM_BINDING_COVERAGE.txt` covers the DOM headers, `CAPI_JSValue.h`, `CAPI_JSBuffer.h`, `CAPI_JSRuntime.h`, `CAPI_JSAPI.h` and `CAPI_JSClass.h`, including managed cleanup and View factories. Other SDK families are outside that report's scope.

`getProperties(names)` returns independently owned values; close every array entry. `getOwnEntries(capacity)` returns a closeable `DomJSOwnEntries` batch with copied names, owning values and the total count, which may exceed capacity. Each call is one SDK enumeration attempt; getters can run script and change the object. `getErrorDetails()` copies all SDK error fields into `DomJSErrorDetails` and releases the native strings.

`getUTF8(capacity)` performs one conversion and returns `DomJSUTF8Result` with success, exact required byte length and copied bytes. Bytes are empty on failure. A too-small buffer can be retried, but each attempt can invoke a non-string value's `toString()` again. Unicode and embedded NUL are preserved.

`context.createFunction(name, call -> ...)` creates a native-backed script function. The SDK holds its Java callback until function collection or page destruction. `DomJSCall` supplies borrowed context, receiver and argument handles, valid only during that invocation. Call `retain()` inside the callback to keep a handle. The bridge consumes and closes a returned handle; return null for script `undefined`. Throw `new DomJSThrow(value)` to throw a script value (also consumed/closed). Other Java exceptions return to the enclosing Java/native caller. Reentrant script calls are supported. Do not capture the function's own owning handle in its callback, since that can keep the function alive.

`context.withJSContextRef(address -> ...)` exposes the SDK's borrowed raw JavaScriptCore context address synchronously for native interop. It returns false without invoking the consumer after page destruction. Use the address only inside that callback on the renderer thread; do not store it. `DomJSType`, `DomJSErrorType` and `DomJSPropertyAttributes` constants are generated from SDK enum declarations.

After loading, view.domDocument() returns native DOM handles that also work with JavaScript disabled. Typed wrappers cover selectors, document/node/fragment mutation, forms, style, classes, events, ranges, selection, lists and triggers through the C API.

```java
try (var document = view.domDocument();
     var heading = document.querySelector("#title")) {
    if (heading != null) heading.setTextContent("Příliš žluťoučký 🐎");
}
```

Close returned handles. Page DOM handles belong to the renderer thread; access/close on another thread throws. Data records and tables belong to the thread that acquired them. Thread-safe data contexts/bindings can be used from any thread, and immutable schemas can be shared across threads. Handles do not keep pages alive across navigation. isAlive reports page lifetime; retain creates an independent handle reference. DomException preserves the SDK error code and message.

```java
try (var triggers = view.createDOMTriggers()) {
    triggers.onDOMReady(document -> {
        try (var title = document.querySelector("#title")) {
            if (title != null) title.setTextContent("Ready");
        }
    });
    triggers.on("#button", "click", 0, (event, button) -> button.setTextContent("Clicked"));
    view.attachDOMTriggers(triggers, 0);
    // Run update/refresh/render, including navigation.
    view.detachDOMTriggers(triggers);
}
```

Callback wrappers are borrowed and invalidated when the callback returns. Explicitly retain document/element handles for later use. Events cannot be retained. Exceptions propagate after the native boundary. Triggers survive navigation while attached. Empty origin-rule arguments use SDK application-content defaults; pass explicit rules for other origins.

DomRect snapshots use CSS pixels relative to the frame viewport. DomBooleanResult preserves success and the separate boolean output: class/attribute toggles return presence; replacement returns replacement status; style setters return parse failure. Nullable Boolean force toggles when null, removes when false and adds when true.

scripts/generate-dom-bindings.py regenerates wrappers; scripts/dom_adapters.py, scripts/js_adapters.py and scripts/js_buffer_adapters.py supply output and ownership adapters. DOM_BINDING_COVERAGE.txt lists declarations still requiring adapters within those headers. DOM data schemas, contexts, model walks, change/action callbacks, payloads, read-only tables, formatters, post-sync tasks, thread-safe contexts, injection filters and DOM–JavaScript interop are exposed. scripts/generate-sdk2-accessors.py generates View/Renderer methods. Feature-dependent GC, tracing and diagnostics throw UnsupportedOperationException when disabled in the Free SDK.

Offline PNG demonstration:

```powershell
./scripts/build.ps1 ':examples:ultralight-java-example-png:run' '--args=--offline C:/output/dom.png'
```

JNI tests cover disabled JavaScript, Unicode, mutation/selectors, syntax errors, style/geometry, callback exceptions, wrong-thread access, event expiry and navigation/triggers.

## Java data model without JavaScript

Create a type builder with view.createDOMDataTypeBuilder(name), add fields with DomDataValueKind constants, and build the program-lifetime descriptor. Create a context with view.createDOMDataContext(), bind a Java walk callback and attach the context before loading application content.

```java
try (var builder = view.createDOMDataTypeBuilder("Hud");
     var context = view.createDOMDataContext()) {
    builder.addField("health", DomDataValueKind.INT64, 0);
    try (var type = builder.build();
         var binding = context.bind("hud", type, record -> record.setInt64(0, player.health()))) {
        view.attachDOMDataContext(context, 0);
        view.loadHTML("<p>{{hud.health}}</p>");
        // Once per application tick: context.sync(); then update/refresh/render.
        view.detachDOMDataContext(context);
    }
}
```

Record handles and every nested record share the walk callback's lifetime. Escaping references throw after the walk returns. Data schemas live for the native program; close the Java descriptors, but avoid creating a fresh schema each frame. Contexts and bindings are owning handles and must stay alive while attached. Closing the final binding handle unbinds its model.

postTask runs after a page has applied the latest data and supplies a borrowed document. postTaskOnce runs once after all attached pages apply it and supplies null. Both callbacks run on the renderer thread.

The offline PNG example displays a model value through {{app.label}} with JavaScript disabled. DOMTest verifies changed model values, nested-record expiry and post-sync callback ordering against the real SDK.

Fields declared Editable (flag 1) can receive change requests through binding.setChangeCallback((slot, value) -> ...). The callback runs inside context.sync(), before the next model walk. Store the requested value in the Java model to accept the edit. DomDataValue copies the SDK value: Boolean, Long, Double, String or DomColor according to its kind. It remains usable after the callback returns. Passing null removes the callback; getChangeCallback returns the Java callback currently registered.

context.defineFormat("hp", value -> value.value() + " HP") formats {{hud.health|hp}} text. A formatter runs on the renderer thread, must produce the same result for the same value, must return non-null text and must not call data-binding APIs. Pass null to remove it. Exceptions from change callbacks and formatters propagate after the native boundary.

DomColor carries the SDK's float RGBA channels, color-space code and flags; rgba() constructs a set sRGB color and unset() removes an inline color property. Element.internStyleProperty() returns a process-local ID for the ByID style setters. DomStyleValue preserves the numeric value and unit. DomValidity copies all form-validity flags and getValidity returns null for elements without form validation. Range.getClientRects() returns copied rectangles; compareBoundaryPoints preserves both success and comparison value through DomIntResult. Schema enum metadata is copied into DomMetadata.

`DomColor.parse(css)` uses the SDK CSS parser through the active platform. Null
or malformed CSS produces an invalid, unset color; embedded NUL is rejected
because the native parse input is a C string. Named/modern CSS colors and
wide-gamut input use the SDK semantics, resolving to sRGB. `toHexString()` uses
SDK serialization: lowercase `#rrggbb` or `#rrggbbaa`, quantized to 8-bit channels.
Unset and invalid colors serialize as empty text. These are also exposed through
`UltralightPlatform.parseColor()` and `colorToHexString()`.

Element.getTextContentUTF8() and getAttributeUTF8() copy exact UTF-8 bytes into byte arrays. A missing attribute returns null; a present empty attribute returns an empty array. The String getter `getAttribute(name)` also distinguishes missing (`null`) from present but empty (`""`) on both providers.
Older JNI builds returned `""` in both cases. See [FFM coverage](FFM.md) for provider-specific limitations.

## Data snapshots and actions

binding.getStagingTable() reads the model as of its last sync. It supports bool/integer/double/string/color/style fields, nullable children and keyed list rows. Close returned tables. A root or object table expires when its binding is closed or unbound; a list-row table and all its descendants also expire at the next sync, including sync through another context alias. Access to an expired table throws before reading native memory.

For an unattached context, call context.acquirePublished() and then context.getPublishedTable(name). This acquired snapshot stays stable across producer syncs and expires at the next acquirePublished(), including calls through retained/borrowed aliases. Attaching a View also invalidates it. SDK published data has one consumer: acquisition and published-table lookup throw while the context is attached to any live View. Detach first. Closing the final owning context handle also detaches it; borrowed context handles remain safe.

binding.setActionCallback(action -> ...) receives DomDataAction with its slot, optional copied row source, copied payload fields and a borrowed staging table. A row source identifies the root list slot and integer/string key; its action slot is in the row schema. Staging access expires at callback return or when the binding is unbound, including closing the last owning handle inside the callback. Copied payload/source values remain usable. Passing null removes the callback; getActionCallback returns the Java handler.

context.postActionWithPayload(binding, slot, fields) and postActionByName(bindingName, actionName, fields) queue actions for the next sync. A null array means no payload. DomDataPayload pairs a field name with DomDataValue; bool, integer, double and string values use Boolean, Long, Double and String. String payloads preserve Unicode and embedded NUL characters. Incorrect Java value types throw CPPException; the SDK returns false for invalid payload/schema combinations or a full queue.

The integration test verifies acquired-snapshot stability, row expiry, all primitive payload types, action callback ownership, and a real HTML ul-for/ul-on:click action with JavaScript disabled.

## Contexts used by workers

view.createDOMDataContextThreadSafe() creates a context that any thread can bind, sync, configure and close. Its binding/context aliases share synchronization and snapshot epochs. Model walk, change and action callbacks run on the thread calling sync. The Java wrappers also serialize table reads and destruction against mutations; tables themselves stay on their acquiring thread. Immutable built schemas may be passed to a worker, while type builders remain on their creating thread.

context.withOwnerTurn(task) executes a Runnable under the context's owner turn. Use it to modify shared model state or handler tables while another worker may sync. Exceptions propagate after the native call. Avoid waiting in a callback for another thread that needs the same context. For shared models, put mutations under the owner turn or use your own synchronization.

Published acquisition stays forbidden until native View detachment completes. The native View collector keeps only an attachment token and a non-owning context reference, so it can signal completion on explicit close or GC without retaining the Java View.

## JavaScript binary data

`context.createArrayBuffer(byte[])` copies bytes into page memory.
`createArrayBufferFromBuffer(ByteBuffer)` and
`createTypedArrayFromBuffer(type, ByteBuffer)` share the remaining range of a
writable direct buffer. They preserve its position and limit. The SDK retains
the direct allocation through a JNI global reference until its Buffer destructor
runs, even when the returned Java value wrapper is closed. A heap or read-only
buffer is rejected. Typed arrays interpret bytes in native byte order; set a
Java buffer's order accordingly when writing multibyte values. Coordinate Java
and page writes on the renderer thread.

`createTypedArray(type, length)` makes a zero-filled array.
`createTypedArrayFromArrayBuffer(type, buffer, byteOffset, length)` makes a view;
the offset must align to the element width and the range must fit.
`DomJSTypedArrayType` constants come from the SDK enum.

`copyArrayBufferBytes()` and `copyArrayBufferViaBuffer()` return Java snapshots.
The second method acquires and destroys a temporary SDK Buffer handle.
`getTypedArrayInfo()` copies the element type, length, byte length, offset and
bytes. Its byte array is defensive, including on reads. These output adapters
avoid exporting page-owned memory addresses whose contents could disappear on
navigation. Snapshots remain usable after page destruction.

The SDK prevents detachment after native byte access, including those snapshot
operations. Before reading bytes, `detachArrayBuffer()` can detach the backing
storage. Type and length inspection and `getTypedArrayBuffer()` preserve this
ability. A detached typed-array snapshot has null bytes and zero lengths;
non-buffer values and values whose page has gone return null snapshots.
All returned context/value handles must still be closed.

## Native JavaScript namespaces and promises

`view.createJSAPI("app.native")` creates an owning namespace definition. Set
number/boolean/string/JSON constants, bind a Java function with
`bindFunction("math.sum", call -> ...)`, then attach it with
`view.attachJSAPI(api, flags, origins)` before loading the page. The supplied
function call has the same borrowed-context/receiver/argument lifetime and
consumed return/throw-value rules as `context.createFunction()`.
Use `DomJSAPIAttachFlags` constants. With no origin rules, the SDK admits
application content. Namespace objects are frozen by default; even mutable
namespaces keep constants read-only, including nested JSON values.

Keep an owning handle alive while the API is in use. `retain()` creates another
owner; `borrow()` creates an independently closeable non-owning reference. Closing
the last owner detaches the API from every View. Stored script function references
then throw `ULJS_DETACHED`. `view.detachJSAPI()` stops event delivery immediately;
its current page keeps the injected namespace until navigating. The definition
also exposes unbind, metadata, schema/dump, diagnostics level and JSON event
emission. Strings passed to SDK C-string APIs reject embedded NUL; JSON can encode
such characters with escapes. `context.getCallDiagnostics()`, `emitDiagnostic()`
and `getDiagnosticsAPI()` expose the SDK's diagnostic facilities.

`context.createPromise()` returns `DomJSPromise`, containing two owned handles:
the value and its resolver. Close both, or close the aggregate. On the renderer
thread use `resolve(value)` or `reject(reason)`; null resolves to undefined. From
another thread use `complete(c -> value)`, which creates the value during a later
renderer update and consumes its returned handle. Throw `DomJSThrow` to reject
with an owned script value. Only the first settlement takes effect. Resolver
completion, status and close serialize against one another; closing a resolver
is permitted from any thread. Closing an unsettled resolver rejects the promise.
Closing one after scheduling completion preserves the scheduled result.

`value.promiseThen(result -> ...)` observes fulfillment or rejection once during
a later update. The context and result are borrowed and expire at callback return;
retain a value if it must outlive the callback. If the page disappears first,
the callback still runs with rejected=true, null result and an already dead context.
Completion factories are skipped after page destruction. Java callback exceptions
propagate at the native/renderer boundary; use `DomJSThrow` for script rejections.

`api.bindAsyncFunction(path, invocation -> ...)` returns a Promise to the script
caller immediately. `invocation.call()` contains borrowed handles; copy arguments
or retain handles before returning. `invocation.resolver()` is owned by the Java
callback and can be passed to a worker, completed and closed there. A
`DomJSThrow` from the callback rejects the promise and closes its resolver. Other
Java failures also close the resolver, preventing a permanently pending promise,
and propagate to the Java/native caller. `resolver.isDetached()` becomes true
when the API's last owner closes; settlement still works for an existing page.

`api.bindProperty(path, getter, setter)` supplies a live native property. The
getter consumes its returned value; the setter borrows the assigned value and
returns whether to accept it. Null setter means read-only. Returning false rejects
the assignment with a TypeError. Both callbacks can use `DomJSThrow` for script
exceptions. Java failures propagate at the native boundary, including through
the older `view.evaluateScript()` API, which preserves the Java setter failure
ahead of the SDK's fallback assignment error.

The page-script example demonstrates a native property and an async sum computed
on an SDK worker, in addition to the synchronous namespace and binary data.

`api.emitEvent(path, argumentFactory)` and `emitEventJSON()` can be posted from
any thread. The factory runs on the renderer thread once per receiving page,
with that page's borrowed context. Return up to 16 values; returned handles are
consumed, including cleanup on failure. Null entries become `undefined`. A
detached API has no recipients and does not invoke the factory.

`view.setJSAPIInjectionFilter(predicate)` overrides the origin-rule verdict in
both directions. The request contains the original View facade, copied origin,
main-frame flag, rule verdict and callback-scoped API. Retain or borrow another
API reference explicitly to keep one beyond the callback. Passing null restores
the origin rules. The View keeps the Java predicate alive; the native adapter
uses weak links so a predicate capturing its View does not form a native-rooted
cycle. Filtering happens when the SDK creates the page's JavaScript context,
which may occur on its first script evaluation. With `ALL_FRAMES`, subframes
also receive a filter decision. Java failures deny injection and propagate at
the native boundary.

## SDK-native JavaScript classes

`view.createJSClass(name)` creates an owning `DomJSClass`. Define its constructor,
destructor, instance methods, properties and static methods before registering
it with `api.registerClass(path, definition)`. Registration or first wrapping
freezes the definition; later changes return false. Closing the class handle
does not invalidate definitions retained by an API or existing instances.

Native instance identities are nonzero `long` values, corresponding to the SDK's
opaque `void*`. JNI never dereferences them. They may identify actual native
allocations or entries in a Java map, as in the Counter example. Keep identities
unique while live, and never give two wrappers ownership of the same allocation
across contexts/classes.

A constructor receives a borrowed `DomJSCall` and returns
`new DomJSConstruction(identity, holder)`. A non-null `AutoCloseable` holder
transfers to the SDK and is closed instead of invoking the class destructor.
Without a holder, the class destructor receives the identity. Null construction
fails with an SDK Error. `DomJSThrow` transfers a consumed script value; Java
failures propagate at the native boundary. Method/property callback arguments
are borrowed, and returned/thrown values are consumed, as with JSAPI functions.
Destructors must not enter JavaScript.

`context.createObjectWithClass(definition, identity, adopt)` creates an owning
value handle; `adopt` controls native instance ownership, independently of that
value handle. Keep non-owning instances alive until detach or page teardown.
`createObjectWithClassHolder()` returns `DomJSClassObject`: its `holderTaken`
flag tells whether the SDK accepted ownership. If false, the holder remains
yours. Repeated wrapping preserves JavaScript identity in the same context.
The binding rejects foreign holders rather than interpreting them as Java
objects. `getInstanceHolder()` borrows the supplied Java token; do not close it.

`detachInstance(definition, takeHolder)` returns a `DomJSDetachedInstance` and
makes later script methods/accessors throw. With `takeHolder`, an unprotected
holder transfers back to Java; close it yourself. Without it, SDK release is
deferred to a renderer update. A null returned holder does not prove ownership
was transferred: protected, destructor-owned and non-owning instances differ.
Track how you created the wrapper.

`protectInstance(definition)` returns an owning `DomJSProtectedInstance` token.
It holds native ownership across wrapper collection, detach and navigation;
close every protection, from any thread. With a live renderer, release happens
on its thread in a later update. After renderer destruction, the SDK releases on
the closing thread. `setExternalMemoryHint(bytes)` accounts for native storage;
zero clears the hint and negative values are rejected.

## JavaScript tasks, workers and weak references

`context.postTask(c -> ...)` accepts calls from any thread using an owning context.
It runs during a later renderer update with a live borrowed context, in posting
order. Nested posts run in a subsequent update. Close or retain the supplied
context according to the usual callback ownership rules: an escaped borrowed
context becomes unusable at callback return. Closing the posting handle does
not cancel the task. Destroying the page cancels it and releases its Java callback.
An asynchronous navigation can still let a task run before the old context dies.
Posting a task on a dead context skips it.

`context.runOnWorker(work, complete)` submits work to the SDK worker pool from any
thread. `work` must not touch page APIs; publish results through thread-safe Java
state for `complete`, which runs on the renderer thread. Completion is nullable.
The operation uses the library's shared worker pool, so it is independent of that
page's navigation. Work exceptions are carried to completion and propagated at
the renderer/native boundary. Completion still runs after a work exception; if
it also throws, its exception is suppressed on the original failure. Pending
work is discarded on renderer shutdown. Work already running finishes, including
its completion callback, during renderer teardown.

`value.createWeakRef()` creates an owning weak object reference, or null for
non-objects. `weak.lock()` returns an owning value handle or null after collection
or page destruction. `setCollectedCallback(c -> ...)` replaces the callback;
null removes it. The callback runs once during a renderer update, with a borrowed
live context, and is skipped if the page or weak reference is destroyed.
Close weak handles on their acquiring renderer thread. Cleaner destruction uses
the SDK's permitted deferred/off-thread destruction path.

`context.addDestroyedCallback(c -> ...)` adds a renderer-thread notification for
navigation, frame removal, View destruction or renderer destruction. The borrowed
context is already dead: use this notification for cleanup, not script execution.
Registering on an already dead context releases the callback without invoking it.

`getHandleStats()` returns copied total/type/weak counts. Some internal handles
are included and destruction can remain counted until a later update. Value
handles can remain counted after navigation until they are destroyed.
`collectGarbage()` uses the borrowed JavaScriptCore context synchronously to
request collection; true means the request was made, not that every unreachable
object was collected. It returns false after the page has gone.

## Trigger injection policy

view.setDOMTriggersInjectionFilter(request -> ...) installs a Predicate on that View; null removes it. The predicate receives a copied origin, main-frame flag and origin-rule verdict, plus a borrowed trigger-set handle. Its boolean result is final and can allow or deny a page independently of the origin rules. The callback runs on the renderer thread. The trigger handle expires at return; call borrow() or retain() inside the callback if needed later. Callback exceptions return false to the SDK and are rethrown at the Java/native boundary.
