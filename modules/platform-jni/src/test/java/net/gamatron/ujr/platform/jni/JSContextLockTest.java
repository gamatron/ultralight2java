package net.gamatron.ujr.platform.jni;

import net.gamatron.ujr.api.UltralightConfigBuilder;
import net.gamatron.ujr.api.UltralightPlatform;
import net.gamatron.ujr.api.UltralightRenderer;
import net.gamatron.ujr.api.UltralightResources;
import net.gamatron.ujr.api.UltralightViewConfigBuilder;
import net.gamatron.ujr.api.filesystem.UltralightFilesystem;
import net.gamatron.ujr.api.util.NioUltralightBuffer;
import net.gamatron.ujr.api.util.UltralightBuffer;
import net.gamatron.ujr.core.UltralightJava;
import net.gamatron.ujr.core.platform.PlatformEnvironment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@org.junit.jupiter.api.TestMethodOrder(org.junit.jupiter.api.MethodOrderer.OrderAnnotation.class)
class JSContextLockTest {
    @TempDir Path cache;

    @Test
    @org.junit.jupiter.api.Order(1)
    void lockedContextProvidesDirectAccessToThePageAndClosesDeterministically() throws Exception {
        java.lang.ref.WeakReference<net.gamatron.ujr.api.javascript.callbacks.JSObjectCallAsFunctionCallback> callbackProbe;
        RawClassProbe classProbe;
        try (var runtime = new UltralightJava(PlatformEnvironment.load())) {
            runtime.activate();
            var platform = UltralightPlatform.instance();
            platform.setFilesystem(new UltralightFilesystem() {
                @Override public boolean fileExists(String path) {
                    return path.startsWith("resources/") && UltralightResources.getResource(path.substring("resources/".length())) != null;
                }
                @Override public String getFileMimeType(String path) { return "application/octet-stream"; }
                @Override public String getFileCharset(String path) { return "utf-8"; }
                @Override public UltralightBuffer openFile(String path) throws IOException {
                    var resource = UltralightResources.getResource(path.substring("resources/".length()));
                    if (resource == null) throw new IOException(path);
                    byte[] bytes;
                    try (var stream = resource.toURL().openStream()) { bytes = stream.readAllBytes(); }
                    return new NioUltralightBuffer(ByteBuffer.allocateDirect(bytes.length).put(bytes).flip());
                }
            });
            platform.usePlatformFontLoader();
            platform.setConfig(new UltralightConfigBuilder().cachePath(cache.toString()).resourcePathPrefix("resources/").build());
            var renderer = UltralightRenderer.getOrCreate();
            var view = renderer.createView(200, 100, new UltralightViewConfigBuilder().accelerated(false).build());
            view.loadHTML("<body>Before</body>", "file:///index.html");
            while (view.isLoading()) renderer.update();

            var context = view.lockJSContext();
            callbackProbe = retainCallbackInScript(context);
            System.gc();
            context.collectGarbage();
            org.junit.jupiter.api.Assertions.assertNotNull(callbackProbe.get(), "Script must retain its native callback data");
            try (var bigint = context.evaluateScript("123456789012345678901234567890n",null,null,1)) {
                assertEquals(net.gamatron.ujr.api.javascript.JSType.BIG_INT,bigint.getType());
                assertEquals("123456789012345678901234567890",bigint.toString());
            }
            try (var function = context.evaluateScript("(() => 42)", null, null, 1);
                 var proxyValue = context.evaluateScript("new Proxy(() => 42, {})", null, null, 1);
                 var proxy = proxyValue.toObject();
                 var number = context.makeNumber(42)) {
                org.junit.jupiter.api.Assertions.assertTrue(function.isFunctionObject());
                org.junit.jupiter.api.Assertions.assertFalse(proxyValue.isFunctionObject());
                org.junit.jupiter.api.Assertions.assertTrue(proxy.isFunction());
                org.junit.jupiter.api.Assertions.assertFalse(number.isFunctionObject());
            }
            try (var error = context.evaluateScript("new TypeError('kůň 🐎')", null, "file:///error.js", 7);
                 var thrownString = context.makeString("plain 🐎")) {
                var details = error.getErrorDetails();
                assertEquals(net.gamatron.ujr.api.javascript.JSErrorType.TYPE_ERROR, details.type());
                assertEquals("kůň 🐎", details.message());
                org.junit.jupiter.api.Assertions.assertNotNull(details.stack());
                assertEquals("file:///error.js", details.sourceURL());
                assertEquals(7, details.line());
                var plain = thrownString.getErrorDetails();
                assertEquals(net.gamatron.ujr.api.javascript.JSErrorType.ERROR, plain.type());
                assertEquals("plain 🐎", plain.message());
                assertEquals(0, plain.line());
            }
            for (var type : net.gamatron.ujr.api.javascript.JSErrorType.values()) {
                try (var error = context.makeTypedError(type, "typed 🐎")) {
                    assertEquals(type, error.getErrorDetails().type());
                    assertEquals("typed 🐎", error.getErrorDetails().message());
                }
            }
            try (var pendingValue = context.evaluateScript("new Promise(() => {})", null, null, 1);
                 var pending = pendingValue.toObject();
                 var fulfilledValue = context.evaluateScript("Promise.resolve(42)", null, null, 1);
                 var fulfilled = fulfilledValue.toObject();
                 var rejectedValue = context.evaluateScript("Promise.reject('rejection 🐎')", null, null, 1);
                 var rejected = rejectedValue.toObject();
                 var ordinaryValue = context.evaluateScript("({})", null, null, 1);
                 var ordinary = ordinaryValue.toObject()) {
                assertEquals(net.gamatron.ujr.api.javascript.JSPromiseStatus.PENDING, pending.getPromiseStatus());
                assertEquals(net.gamatron.ujr.api.javascript.JSPromiseStatus.FULFILLED, fulfilled.getPromiseStatus());
                assertEquals(net.gamatron.ujr.api.javascript.JSPromiseStatus.REJECTED, rejected.getPromiseStatus());
                try (var result = pending.getPromiseResult()) {
                    org.junit.jupiter.api.Assertions.assertTrue(result.isUndefined());
                }
                try (var result = fulfilled.getPromiseResult()) { assertEquals(42, result.toNumber()); }
                try (var result = rejected.getPromiseResult()) { assertEquals("rejection 🐎", result.toString()); }
                org.junit.jupiter.api.Assertions.assertTrue(rejected.markPromiseAsHandled());
                org.junit.jupiter.api.Assertions.assertNull(ordinary.getPromiseStatus());
                org.junit.jupiter.api.Assertions.assertNull(ordinary.getPromiseResult());
                org.junit.jupiter.api.Assertions.assertFalse(ordinary.markPromiseAsHandled());
                org.junit.jupiter.api.Assertions.assertFalse(ordinary.setExternalMemoryHint(1024));
                assertThrows(IllegalArgumentException.class, () -> ordinary.setExternalMemoryHint(-1));
                org.junit.jupiter.api.Assertions.assertTrue(ordinary.freeze());
                ordinary.setProperty("forbidden", fulfilledValue);
                org.junit.jupiter.api.Assertions.assertFalse(ordinary.hasProperty("forbidden"));
            }
            try (var bufferValue = context.evaluateScript("globalThis.rawBuffer = new ArrayBuffer(8)", null, null, 1);
                 var buffer = bufferValue.toObject()) {
                org.junit.jupiter.api.Assertions.assertFalse(buffer.isArrayBufferDetached());
                org.junit.jupiter.api.Assertions.assertTrue(buffer.detachArrayBuffer());
                org.junit.jupiter.api.Assertions.assertTrue(buffer.isArrayBufferDetached());
                try (var length = buffer.getProperty("byteLength")) { assertEquals(0, length.toNumber()); }
            }
            verifyRawBulkProperties(context);
            verifyRawFunctions(context, runtime);
            classProbe = verifyRawExtendedClasses(context, runtime);
            try (var global = context.getGlobalObject();
                 var documentValue = global.getProperty("document");
                 var document = documentValue.toObject();
                 var bodyValue = document.getProperty("body");
                 var body = bodyValue.toObject();
                 var newText = context.makeString("After")) {
                body.setProperty("textContent", newText);
                try (var actual = body.getProperty("textContent")) {
                    assertEquals("After", actual.toString());
                }
            } finally {
                context.close();
            }
            assertThrows(IllegalStateException.class, context::getGlobalObject);
        }
        long deadline = System.nanoTime() + 5_000_000_000L;
        while ((callbackProbe.get() != null || classProbe.callback().get() != null) && System.nanoTime() < deadline) {
            System.gc();
            Thread.sleep(10);
        }
        org.junit.jupiter.api.Assertions.assertNull(callbackProbe.get(), "SDK function finalization must release its JNI callback reference");
        org.junit.jupiter.api.Assertions.assertNull(classProbe.callback().get(), "Runtime teardown must release class metadata callbacks");
        org.junit.jupiter.api.Assertions.assertTrue(classProbe.finalized().get() > 0, "Extended class finalization must execute");
    }

    private static java.lang.ref.WeakReference<net.gamatron.ujr.api.javascript.callbacks.JSObjectCallAsFunctionCallback>
    retainCallbackInScript(net.gamatron.ujr.api.javascript.JSContext context) throws Exception {
        byte[] captured = {42};
        net.gamatron.ujr.api.javascript.callbacks.JSObjectCallAsFunctionCallback callback =
                (ctx,name,function,self,args) -> ctx.makeNumber(captured[0]);
        try (var function = context.makeFunctionWithData("retained", callback);
             var global = context.getGlobalObject()) {
            global.setProperty("retainedRawCallback", function);
        }
        return new java.lang.ref.WeakReference<>(callback);
    }
    private static void verifyRawBulkProperties(net.gamatron.ujr.api.javascript.JSContext context) throws Exception {
        var attributes = java.util.Set.<net.gamatron.ujr.api.javascript.JSPropertyAttribute>of();
        try (var first = context.makeString("first 🐎"); var second = context.makeNumber(42);
             var object = context.makeObjectWithProperties(new String[]{"kůň 🐎", "second"},
                     new net.gamatron.ujr.api.javascript.JSValue[]{first, second})) {
            var values = object.getProperties("second", "missing", "kůň 🐎");
            try {
                assertEquals(42, values[0].toNumber());
                org.junit.jupiter.api.Assertions.assertTrue(values[1].isUndefined());
                assertEquals("first 🐎", values[2].toString());
            } finally { for (var value : values) value.close(); }
            org.junit.jupiter.api.Assertions.assertTrue(object.setProperties(new String[]{"second"},
                    new net.gamatron.ujr.api.javascript.JSValue[]{first}, attributes));
            try (var entries = object.getOwnEntries(0, 1)) {
                assertEquals(2, entries.totalCount());
                org.junit.jupiter.api.Assertions.assertArrayEquals(new String[]{"kůň 🐎"}, entries.names());
                assertEquals("first 🐎", entries.values()[0].toString());
            }
            try (var entries = object.getOwnEntries(1, 10)) {
                assertEquals(2, entries.totalCount());
                org.junit.jupiter.api.Assertions.assertArrayEquals(new String[]{"second"}, entries.names());
            }
            try (var count = object.getOwnEntries(0, 0); var outside = object.getOwnEntries(999, 2)) {
                assertEquals(2, count.totalCount());
                assertEquals(0, count.values().length);
                assertEquals(0, outside.values().length);
            }
            assertThrows(IllegalArgumentException.class, () -> object.getOwnEntries(-1, 1));
            assertThrows(IllegalArgumentException.class, () -> object.getProperties("invalid\0name"));
            assertThrows(IllegalArgumentException.class, () -> object.setProperties(new String[]{"a"},
                    new net.gamatron.ujr.api.javascript.JSValue[0], attributes));
            try (var other = new net.gamatron.ujr.api.javascript.JSGlobalContext((net.gamatron.ujr.api.javascript.JSClass) null);
                 var foreign = other.makeString("different group")) {
                assertThrows(net.gamatron.ujr.platform.jni.exception.CPPException.class,
                        () -> object.defineProperty("foreign", foreign, attributes));
            }
            org.junit.jupiter.api.Assertions.assertTrue(object.defineProperty("own", second,
                    java.util.Set.of(net.gamatron.ujr.api.javascript.JSPropertyAttribute.DONT_ENUM)));
            try (var entries = object.getOwnEntries(0, 10)) { assertEquals(2, entries.totalCount()); }
            try (var getterValue = context.evaluateScript("(() => 77)", null, null, 1);
                 var getter = getterValue.toObject()) {
                org.junit.jupiter.api.Assertions.assertTrue(object.defineAccessor("computed 🐎", getter, null, attributes));
                try (var value = object.getProperty("computed 🐎")) { assertEquals(77, value.toNumber()); }
            }
            assertThrows(IllegalArgumentException.class, () -> object.defineAccessor("none", null, null, attributes));
            try (var inheritedValue = context.evaluateScript("Object.create({set own(v) { throw new Error('setter ran'); }})",null,null,1);
                 var inherited = inheritedValue.toObject()) {
                org.junit.jupiter.api.Assertions.assertTrue(inherited.defineProperty("own", first, attributes));
                try (var value = inherited.getProperty("own")) { assertEquals("first 🐎", value.toString()); }
            }
            try (var failingValue = context.evaluateScript("({get fail() {throw new TypeError('get failed');}, set fail(v) {throw new RangeError('set failed');}})",null,null,1);
                 var failing = failingValue.toObject()) {
                var exception = assertThrows(net.gamatron.ujr.api.javascript.JavaScriptValueException.class,
                        () -> failing.getProperties("fail"));
                try (var value = exception.getValue()) { assertEquals("get failed", value.getErrorDetails().message()); }
                exception = assertThrows(net.gamatron.ujr.api.javascript.JavaScriptValueException.class,
                        () -> failing.setProperties(new String[]{"before", "fail"},
                                new net.gamatron.ujr.api.javascript.JSValue[]{first, second}, attributes));
                try (var value = exception.getValue()) { assertEquals("set failed", value.getErrorDetails().message()); }
                try (var value = failing.getProperty("before")) { assertEquals("first 🐎", value.toString()); }
                exception = assertThrows(net.gamatron.ujr.api.javascript.JavaScriptValueException.class,
                        () -> failing.getOwnEntries(0, 5));
                exception.getValue().close();
            }
        }
    }

    private static void verifyRawFunctions(net.gamatron.ujr.api.javascript.JSContext context, UltralightJava runtime) throws Exception {
        final int capturedData = 40;
        try (var function = context.makeFunctionWithData("callback 🐎", (ctx,name,fn,self,args) -> {
            assertEquals("callback 🐎", name);
            assertThrows(IllegalStateException.class, runtime::close);
            return ctx.makeNumber(capturedData + args[0].toNumber());
        }); var global = context.getGlobalObject(); var number = context.makeNumber(2)) {
            org.junit.jupiter.api.Assertions.assertTrue(function.isFunctionObject());
            global.setProperty("rawFunction", function);
            try (var result = function.callAsFunction(null, number)) { assertEquals(42, result.toNumber()); }
            try (var result = context.evaluateScript("rawFunction.bind(null, 2)() + rawFunction.call(null, 2) + rawFunction.apply(null, [2])",null,null,1)) {
                assertEquals(126, result.toNumber());
            }
            global.deleteProperty("rawFunction");
        }
        try (var error = context.makeTypedError(net.gamatron.ujr.api.javascript.JSErrorType.RANGE_ERROR, "callback error 🐎");
             var function = context.makeFunctionWithData(null, (ctx,name,fn,self,args) -> {
                 throw new net.gamatron.ujr.api.javascript.JavaScriptValueException(error, "expected");
             })) {
            var exception = assertThrows(net.gamatron.ujr.api.javascript.JavaScriptValueException.class,
                    () -> function.callAsFunction(null));
            try (var thrown = exception.getValue()) {
                org.junit.jupiter.api.Assertions.assertTrue(thrown.isStrictEqual(error));
                assertEquals("callback error 🐎", thrown.getErrorDetails().message());
            }
        }
        try (var function = context.makeFunctionWithData("failure", (ctx,name,fn,self,args) -> {
            throw new IllegalArgumentException("Java failure 🐎");
        })) {
            var exception = assertThrows(net.gamatron.ujr.api.javascript.JavaScriptValueException.class,
                    () -> function.callAsFunction(null));
            try (var thrown = exception.getValue()) {
                assertEquals("java.lang.IllegalArgumentException: Java failure 🐎", thrown.getErrorDetails().message());
            }
        }
        try (var other = new net.gamatron.ujr.api.javascript.JSGlobalContext((net.gamatron.ujr.api.javascript.JSClass) null);
             var foreignError = other.makeTypedError(net.gamatron.ujr.api.javascript.JSErrorType.ERROR, "foreign");
             var function = context.makeFunctionWithData("foreignFailure", (ctx,name,fn,self,args) -> {
                 throw new net.gamatron.ujr.api.javascript.JavaScriptValueException(foreignError, "foreign");
             })) {
            var exception = assertThrows(net.gamatron.ujr.api.javascript.JavaScriptValueException.class,
                    () -> function.callAsFunction(null));
            try (var thrown = exception.getValue()) {
                assertEquals(net.gamatron.ujr.api.javascript.JSErrorType.TYPE_ERROR, thrown.getErrorDetails().type());
                assertEquals("Callback exception belongs to a different JavaScript context group", thrown.getErrorDetails().message());
            }
        }
        try (var clazz = new net.gamatron.ujr.api.javascript.JSClassBuilder("ExternalMemory").onFinalize(object -> {}).build();
             var object = context.makeObject(clazz)) {
            org.junit.jupiter.api.Assertions.assertTrue(object.setExternalMemoryHint(1024));
            org.junit.jupiter.api.Assertions.assertTrue(object.setExternalMemoryHint(0));
        }
    }

    @Test
    @org.junit.jupiter.api.Order(2)
    void rawClassFinalizerFailureStillReleasesRuntimeMetadata() throws Exception {
        var expected = new IllegalStateException("raw finalizer failure 🐎");
        var runtime = new UltralightJava(PlatformEnvironment.load());
        runtime.activate();
        var calls = new java.util.concurrent.atomic.AtomicInteger();
        var clazz = new net.gamatron.ujr.api.javascript.JSClassBuilder("ThrowingFinalizer")
                .onFinalize(object -> {
                    calls.incrementAndGet();
                    assertThrows(IllegalStateException.class, runtime::close);
                    throw expected;
                }).build();
        var context = new net.gamatron.ujr.api.javascript.JSGlobalContext((net.gamatron.ujr.api.javascript.JSClass)null);
        var initializeFailure = new IllegalStateException("raw initialize failure 🐎");
        try (var failingInit = new net.gamatron.ujr.api.javascript.JSClassBuilder("ThrowingInitialize")
                .onInitialize((ctx,obj) -> {
                    assertThrows(IllegalStateException.class, runtime::close);
                    throw initializeFailure;
                }).build()) {
            org.junit.jupiter.api.Assertions.assertSame(initializeFailure,
                    assertThrows(IllegalStateException.class, () -> context.makeObject(failingInit)));
        }
        var object = context.makeObject(clazz);
        org.junit.jupiter.api.Assertions.assertSame(expected, assertThrows(IllegalStateException.class, runtime::close));
        assertEquals(1, calls.get());
        assertThrows(IllegalStateException.class, object::getPrototype);
        // A fresh environment can activate and close after the failing finalizer.
        try (var next = new UltralightJava(PlatformEnvironment.load())) { next.activate(); }
    }

    private record RawClassProbe(
            java.lang.ref.WeakReference<net.gamatron.ujr.api.javascript.callbacks.JSObjectCallAsFunctionCallback> callback,
            java.util.concurrent.atomic.AtomicInteger finalized) {}

    private static RawClassProbe verifyRawExtendedClasses(net.gamatron.ujr.api.javascript.JSContext context, UltralightJava runtime) throws Exception {
        var finalized = new java.util.concurrent.atomic.AtomicInteger();
        byte[] captured = {42};
        net.gamatron.ujr.api.javascript.callbacks.JSObjectCallAsFunctionCallback callback = (ctx,name,fn,self,args) -> {
            assertEquals("answer 🐎", name);
            assertThrows(IllegalStateException.class, runtime::close);
            return ctx.makeNumber(captured[0]);
        };
        var property = new java.util.concurrent.atomic.AtomicInteger(7);
        try (var parent = new net.gamatron.ujr.api.javascript.JSClassBuilder("RawParent")
                     .staticFunction("base", (ctx,name,fn,self,args) -> ctx.makeNumber(10))
                     .onFinalize(object -> finalized.incrementAndGet()).build();
             var child = new net.gamatron.ujr.api.javascript.JSClassBuilder("RawChild")
                     .parentClass(parent)
                     .staticFunction("answer 🐎", callback)
                     .staticValue("value", (ctx,object,name) -> ctx.makeNumber(property.get()),
                             (ctx,object,name,value) -> { property.set((int)value.toNumber()); return true; })
                     .onFinalize(object -> finalized.incrementAndGet()).build();
             var object = context.makeObject(child);
             var standalone = new net.gamatron.ujr.api.javascript.JSGlobalContext(child);
             var global = context.getGlobalObject();
             var methodValue = object.getProperty("answer 🐎");
             var method = methodValue.toObject();
             var number = context.makeNumber(9)) {
            global.setProperty("rawClassInstance", object);
            object.setProperty("value", number);
            try (var value = object.getProperty("value")) { assertEquals(9, value.toNumber()); }
            try (var noPrototype = new net.gamatron.ujr.api.javascript.JSClassBuilder("NoAutomaticPrototype")
                         .attribute(net.gamatron.ujr.api.javascript.JSClassAttribute.NO_AUTOMATIC_PROTOTYPE)
                         .staticFunction("direct 🐎", (ctx,name,fn,self,args) -> {
                             assertEquals("direct 🐎", name);
                             assertThrows(IllegalStateException.class, runtime::close);
                             return ctx.makeNumber(24);
                         }).build();
                 var plain = context.makeObject(noPrototype);
                 var prototype = plain.getPrototype();
                 var defaultPrototype = context.evaluateScript("Object.prototype",null,null,1)) {
                org.junit.jupiter.api.Assertions.assertTrue(prototype.isStrictEqual(defaultPrototype));
                try (var methodValue2 = plain.getProperty("direct 🐎"); var direct = methodValue2.toObject();
                     var result = direct.callAsFunction(plain)) { assertEquals(24, result.toNumber()); }
            }
            parent.close(); child.close();
            try (var value = standalone.evaluateScript("base() + globalThis['answer 🐎']()", null,null,1)) {
                assertEquals(52, value.toNumber());
            }
            try (var value = context.evaluateScript("rawClassInstance.base() + rawClassInstance['answer 🐎']()",null,null,1)) {
                assertEquals(52, value.toNumber());
            }
            try (var value = context.evaluateScript("Object.getPrototypeOf(rawClassInstance)['answer 🐎'].call(null)", null,null,1)) {
                assertEquals(42, value.toNumber());
            }
            global.deleteProperty("rawClassInstance");
            object.close();
            context.collectGarbage();
            try (var value = method.callAsFunction(null)) { assertEquals(42, value.toNumber()); }
        }
        return new RawClassProbe(new java.lang.ref.WeakReference<>(callback), finalized);
    }

}
