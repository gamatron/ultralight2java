# Native DOM with SDK 2

After loading, view.domDocument() returns native DOM handles that also work with JavaScript disabled. Typed wrappers cover selectors, document/node/fragment mutation, forms, style, classes, events, ranges, selection, lists and triggers through the C API.

```java
try (var document = view.domDocument();
     var heading = document.querySelector("#title")) {
    if (heading != null) heading.setTextContent("Příliš žluťoučký 🐎");
}
```

Close returned handles. They belong to the renderer thread; access/close on another thread throws. Handles do not keep pages alive across navigation. isAlive reports page lifetime; retain creates an independent handle reference. DomException preserves the SDK error code and message.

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

scripts/generate-dom-bindings.py regenerates wrappers and scripts/dom_adapters.py supplies output-structure adapters. DOM_BINDING_COVERAGE.txt lists declarations still requiring adapters. DOM data schemas, contexts, model walks, change/action callbacks, payloads, read-only tables, formatters and post-sync tasks are exposed. Thread-safe context creation/owner turns, JS interop and injection filters still require adapters. scripts/generate-sdk2-accessors.py generates View/Renderer methods. Feature-dependent GC, tracing and diagnostics throw UnsupportedOperationException when disabled in the Free SDK.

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

postTask runs after a page has applied the latest data and supplies a borrowed document. postTaskOnce runs once after all attached pages apply it and supplies null. The current Java wrappers require the acquiring renderer thread; the thread-safe C API context factory is not yet exposed.

The offline PNG example displays a model value through {{app.label}} with JavaScript disabled. DOMTest verifies changed model values, nested-record expiry and post-sync callback ordering against the real SDK.

Fields declared Editable (flag 1) can receive change requests through binding.setChangeCallback((slot, value) -> ...). The callback runs inside context.sync(), before the next model walk. Store the requested value in the Java model to accept the edit. DomDataValue copies the SDK value: Boolean, Long, Double, String or DomColor according to its kind. It remains usable after the callback returns. Passing null removes the callback; getChangeCallback returns the Java callback currently registered.

context.defineFormat("hp", value -> value.value() + " HP") formats {{hud.health|hp}} text. A formatter runs on the renderer thread, must produce the same result for the same value, must return non-null text and must not call data-binding APIs. Pass null to remove it. Exceptions from change callbacks and formatters propagate after the native boundary.

DomColor carries the SDK's float RGBA channels, color-space code and flags; rgba() constructs a set sRGB color and unset() removes an inline color property. Element.internStyleProperty() returns a process-local ID for the ByID style setters. DomStyleValue preserves the numeric value and unit. DomValidity copies all form-validity flags and getValidity returns null for elements without form validation. Range.getClientRects() returns copied rectangles; compareBoundaryPoints preserves both success and comparison value through DomIntResult. Schema enum metadata is copied into DomMetadata.

Element.getTextContentUTF8() and getAttributeUTF8() copy exact UTF-8 bytes into byte arrays. A missing attribute returns null; a present empty attribute returns an empty array. The String getters remain available.

## Data snapshots and actions

binding.getStagingTable() reads the model as of its last sync. It supports bool/integer/double/string/color/style fields, nullable children and keyed list rows. Close returned tables. A root or object table expires when its binding is closed or unbound; a list-row table and all its descendants also expire at the next sync, including sync through another context alias. Access to an expired table throws before reading native memory.

For an unattached context, call context.acquirePublished() and then context.getPublishedTable(name). This acquired snapshot stays stable across producer syncs and expires at the next acquirePublished(), including calls through retained/borrowed aliases. Attaching a View also invalidates it. SDK published data has one consumer: acquisition and published-table lookup throw while the context is attached to any live View. Detach first. Closing the final owning context handle also detaches it; borrowed context handles remain safe.

binding.setActionCallback(action -> ...) receives DomDataAction with its slot, optional copied row source, copied payload fields and a borrowed staging table. A row source identifies the root list slot and integer/string key; its action slot is in the row schema. Staging access expires at callback return or when the binding is unbound, including closing the last owning handle inside the callback. Copied payload/source values remain usable. Passing null removes the callback; getActionCallback returns the Java handler.

context.postActionWithPayload(binding, slot, fields) and postActionByName(bindingName, actionName, fields) queue actions for the next sync. A null array means no payload. DomDataPayload pairs a field name with DomDataValue; bool, integer, double and string values use Boolean, Long, Double and String. String payloads preserve Unicode and embedded NUL characters. Incorrect Java value types throw CPPException; the SDK returns false for invalid payload/schema combinations or a full queue.

The integration test verifies acquired-snapshot stability, row expiry, all primitive payload types, action callback ownership, and a real HTML ul-for/ul-on:click action with JavaScript disabled.
