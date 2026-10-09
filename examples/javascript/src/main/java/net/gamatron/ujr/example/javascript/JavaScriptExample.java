package net.gamatron.ujr.example.javascript;

import net.gamatron.ujr.api.javascript.*;
import net.gamatron.ujr.core.UltralightJava;
import net.gamatron.ujr.core.platform.PlatformEnvironment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class JavaScriptExample {
    public static void main(String[] args) throws Exception {
        // For setup explanation, see PNG example
        Logger logger = LogManager.getLogger(JavaScriptExample.class);
        logger.info("Starting Ultralight Java JavaScript example...");

        PlatformEnvironment environment = PlatformEnvironment.load();
        logger.info("Platform environment has been loaded!");

        try (UltralightJava ujr = new UltralightJava(environment)) {
            ujr.activate();
            logger.info("Ultralight Java has been activated on the thread {}!", Thread.currentThread().getName());
            if (java.util.Arrays.asList(args).contains("--page")) {
                runPageScriptExample();
                return;
            }

            // In this example we will only use JavaScript core directly, so no Ultralight view is ever created.
            // A View also provides the SDK 2 owning page API through UltralightView#jsContext(), but
            // here we manually create the context.

            JSGlobalContext context = new JSGlobalContext((JSClass) null);

            // We can set a name for the context. This is only useful for debugging.
            context.setName("TestContext");
            runRawSDK2Example(context);

            try {
                // Create the custom object and make it available on the global object
                JSObject customObject = context.makeObject(CustomJavaScriptClass.getJavaScriptClass());
                context.getGlobalObject().setProperty("customObject", customObject);

                // Evaluate some JavaScript code
                context.evaluateScript("customObject.test = 42;\n" +
                        "\n" +
                        "new customObject();\n" +
                        "customObject();\n" +
                        "\n" +
                        "delete customObject.test;\n" +
                        "delete customObject;\n", null, null, 1);
            } catch (JavaScriptValueException e) {
                logger.error("Failed to run demo JavaScript code", e);
            }
        }
    }

    private static void runRawSDK2Example(JSContext context) throws Exception {
        int capturedData = 40;
        try (var function = context.makeFunctionWithData("addCaptured", (ctx,name,fn,self,arguments) ->
                     ctx.makeNumber(capturedData + arguments[0].toNumber()));
             var number = context.makeNumber(2); var label = context.makeString("Java 🐎");
             var object = context.makeObjectWithProperties(new String[]{"label", "add"}, new JSValue[]{label, function});
             var result = function.callAsFunction(null, number);
             var entries = object.getOwnEntries(0, 8);
             var error = context.makeTypedError(JSErrorType.TYPE_ERROR, "SDK 2 copied details 🐎")) {
            if (!function.isFunctionObject() || result.toNumber() != 42 || entries.totalCount() != 2)
                throw new IllegalStateException("Raw SDK 2 function/bulk properties failed");
            if (!"SDK 2 copied details 🐎".equals(error.getErrorDetails().message()))
                throw new IllegalStateException("Raw SDK 2 error details failed");
            System.out.println("SDK 2 raw JavaScriptCore example PASS: captured function=42, own entries=2, typed error");
        }
    }

    private static void runPageScriptExample() throws Exception {
        var platform = net.gamatron.ujr.api.UltralightPlatform.instance();
        platform.usePlatformFontLoader();
        platform.setFilesystem(new net.gamatron.ujr.api.filesystem.UltralightFilesystem() {
            private java.net.URI resource(String path) {
                return path.startsWith("resources/") ? net.gamatron.ujr.api.UltralightResources.getResource(path.substring(10)) : null;
            }
            @Override public boolean fileExists(String path) { return path.endsWith("example.imgsrc") || resource(path) != null; }
            @Override public String getFileMimeType(String path) { return "application/octet-stream"; }
            @Override public String getFileCharset(String path) { return "utf-8"; }
            @Override public net.gamatron.ujr.api.util.UltralightBuffer openFile(String path) throws java.io.IOException {
                if (path.endsWith("example.imgsrc")) {
                    byte[] bytes = "IMGSRC-V1\nexample-image\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
                    return new net.gamatron.ujr.api.util.NioUltralightBuffer(java.nio.ByteBuffer.allocateDirect(bytes.length).put(bytes).flip());
                }
                var uri = resource(path); if (uri == null) throw new java.io.IOException(path);
                byte[] bytes;
                try (var input = uri.toURL().openStream()) { bytes = input.readAllBytes(); }
                return new net.gamatron.ujr.api.util.NioUltralightBuffer(java.nio.ByteBuffer.allocateDirect(bytes.length).put(bytes).flip());
            }
        });
        platform.setConfig(new net.gamatron.ujr.api.UltralightConfigBuilder()
            .cachePath(System.getProperty("java.io.tmpdir")).resourcePathPrefix("resources/").build());
        var nativeThreads = new java.util.concurrent.atomic.AtomicInteger();
        platform.setThreadFactory(request -> { request.startNativeThread(); nativeThreads.incrementAndGet(); });
        var renderer = net.gamatron.ujr.api.UltralightRenderer.getOrCreate();
        try (var imageBitmap = new net.gamatron.ujr.api.bitmap.UltralightBitmap(4,4,net.gamatron.ujr.api.bitmap.UlBitmapFormat.BGRA8_UNORM_SRGB);
             var image = net.gamatron.ujr.api.image.UltralightImageSource.fromBitmap(imageBitmap);
             var view = renderer.createView(200, 100, new net.gamatron.ujr.api.UltralightViewConfigBuilder().enableJavascript(true).build());
             var api = view.createJSAPI("example.native"); var counterClass = view.createJSClass("Counter")) {
            var counters = new java.util.HashMap<Long, java.util.concurrent.atomic.AtomicInteger>();
            var identities = new java.util.concurrent.atomic.AtomicLong();
            counterClass.setConstructor(call -> {
                long id = identities.incrementAndGet();
                counters.put(id, new java.util.concurrent.atomic.AtomicInteger(call.arguments()[0].toNumber().intValue()));
                return new net.gamatron.ujr.api.dom.DomJSConstruction(id, () -> counters.remove(id));
            });
            counterClass.addMethod("add", invocation -> invocation.call().context().createValueNumber(
                    counters.get(invocation.instance()).addAndGet(invocation.call().arguments()[0].toNumber().intValue())),
                    net.gamatron.ujr.api.dom.DomJSPropertyAttributes.DONT_ENUM);
            counterClass.addProperty("count", invocation -> invocation.context().createValueNumber(counters.get(invocation.instance()).get()), null);
            if (!api.registerClass("Counter", counterClass)) throw new IllegalStateException("Could not register Counter");
            var cssColor = net.gamatron.ujr.api.dom.DomColor.parse("rgb(0 255 0 / 50%)");
            if (!cssColor.isSet() || !"#00ff0080".equals(cssColor.toHexString())) throw new IllegalStateException("SDK CSS color failed");
            System.out.println("SDK 2 color example PASS: " + cssColor.toHexString());
            try (var base = net.gamatron.ujr.api.url.UltralightURL.parse("https://example.com/docs/index.html");
                 var link = base.resolve("../search")) {
                link.appendQueryParameter("q", "Java 🐎 & SDK 2");
                if (!link.isValid() || !"Java 🐎 & SDK 2".equals(link.getQueryParameter("q")))
                    throw new IllegalStateException("SDK URL resolution failed");
                api.setConstantString("searchURL", link.getString());
                System.out.println("SDK 2 URL example PASS: " + link.getString());
            }
            api.setConstantString("title", "Java binding 🐎");
            api.bindFunction("sum", call -> call.context().createValueNumber(call.arguments()[0].toNumber() + call.arguments()[1].toNumber()));
            api.bindProperty("label", context -> context.createValueString("Live property 🐎"), null);
            api.bindAsyncFunction("sumAsync", invocation -> {
                double a = invocation.call().arguments()[0].toNumber(), b = invocation.call().arguments()[1].toNumber();
                var resolver = invocation.resolver();
                invocation.call().context().runOnWorker(() -> {
                    try { resolver.complete(context -> context.createValueNumber(a + b)); }
                    finally { resolver.close(); }
                }, null);
            });
            if (!view.attachJSAPI(api, 0)) throw new IllegalStateException("Could not attach the page API");
            fillImage(imageBitmap,0xff0080ff); platform.addImageSource("example-image",image);
            view.loadHTML("<img style='position:fixed;top:0;left:0;width:16px;height:16px' src='file:///example.imgsrc'><p id='message'>Before</p>", "file:///page-script.html");
            long deadline = System.nanoTime() + 10_000_000_000L;
            do {
                renderer.update();
                if (System.nanoTime() > deadline) throw new IllegalStateException("Page script example load timed out");
                Thread.sleep(1);
            } while (view.isLoading());
            checkImagePixel(renderer,view,0xff0080ff);
            fillImage(imageBitmap,0xff00ff80); image.invalidate(); checkImagePixel(renderer,view,0xff00ff80);
            System.out.println("SDK 2 ImageSource example PASS: loaded bitmap and invalidated pixels");
            try (var context = view.jsContext(); var document = view.domDocument(); var element = document.getElementById("message");
                 var value = element.getJSValue(context); var roundTrip = value.asElement();
                 var function = context.evaluate("(function(a,b) {return a+b})", "example.js");
                 var first = context.createValueNumber(20); var second = context.createValueNumber(22);
                 var sum = function.call(null, new net.gamatron.ujr.api.dom.DomJSValue[]{first, second})) {
                roundTrip.setTextContent("Java → DOM → JavaScript 🐎");
                try (var text = context.evaluate("document.getElementById('message').textContent", "example.js")) {
                    if (!"Java → DOM → JavaScript 🐎".equals(text.toScriptString()) || sum.toNumber() != 42)
                        throw new IllegalStateException("Page script/DOM round trip failed");
                    System.out.println("SDK 2 page script example PASS: " + text.toScriptString() + ", sum=" + sum.toNumber());
                }
                // Java and script share this direct allocation. Keep mutations on
                // the renderer thread; output snapshots remain safe after navigation.
                var bytes = java.nio.ByteBuffer.allocateDirect(3).put(new byte[]{10,20,30}).flip();
                try (var binary = context.createTypedArrayFromBuffer(net.gamatron.ujr.api.dom.DomJSTypedArrayType.UINT8, bytes);
                     var global = context.getGlobalObject()) {
                    global.setProperty("binary", binary, 0);
                    try (var result = context.evaluate("binary[1]=77; Array.from(binary).join(',')", "example.js")) {
                        if (bytes.get(1) != 77 || !"10,77,30".equals(result.toScriptString()))
                            throw new IllegalStateException("Shared page buffer failed");
                        if (!java.util.Arrays.equals(new byte[]{10,77,30}, binary.getTypedArrayInfo().bytes()))
                            throw new IllegalStateException("Page buffer snapshot failed");
                        System.out.println("SDK 2 shared buffer example PASS: " + result.toScriptString());
                    }
                }
                try (var result = context.evaluate("example.native.title + ': ' + example.native.sum(20,22)", "example.js")) {
                    if (!"Java binding 🐎: 42".equals(result.toScriptString())) throw new IllegalStateException("Native namespace failed");
                    System.out.println("SDK 2 namespace example PASS: " + result.toScriptString());
                }
                try (var result = context.evaluate("window.counter=new example.native.Counter(20); counter.add(22); String(counter.count)", "class.js")) {
                    if (!"42".equals(result.toScriptString())) throw new IllegalStateException("Native Counter class failed");
                    System.out.println("SDK 2 native class example PASS: count=" + result.toScriptString());
                }
                try (var label = context.evaluate("example.native.label", "property.js");
                     var promise = context.evaluate("example.native.sumAsync(20,22)", "async.js")) {
                    if (!"Live property 🐎".equals(label.toScriptString())) throw new IllegalStateException("Native property failed");
                    var settled = new java.util.concurrent.atomic.AtomicBoolean();
                    promise.promiseThen(result -> {
                        if (result.rejected() || result.result().toNumber() != 42)
                            throw new IllegalStateException("Async namespace result failed");
                        settled.set(true);
                    });
                    long asyncDeadline = System.nanoTime() + 10_000_000_000L;
                    while (!settled.get()) {
                        renderer.update();
                        if (System.nanoTime() > asyncDeadline) throw new IllegalStateException("Async namespace timed out");
                        Thread.sleep(1);
                    }
                    System.out.println("SDK 2 async/property example PASS: " + label.toScriptString() + ", sum=42");
                }
            }
            view.loadHTML("<p>Native class teardown</p>", "file:///page-script.html");
            long cleanupDeadline = System.nanoTime() + 10_000_000_000L;
            while (!counters.isEmpty()) {
                renderer.update();
                if (System.nanoTime() > cleanupDeadline) throw new IllegalStateException("Native Counter cleanup timed out");
                Thread.sleep(1);
            }
            System.out.println("SDK 2 native class cleanup PASS");
            view.evaluateScript("window.workerResult=null; window.worker=new Worker(URL.createObjectURL(new Blob(['postMessage(42)'],{type:'application/javascript'}))); worker.onmessage=e=>{workerResult=e.data;worker.terminate()};");
            long workerDeadline = System.nanoTime() + 10_000_000_000L;
            while (!"42".equals(view.evaluateScript("String(window.workerResult)"))) {
                renderer.update();
                if (System.nanoTime() > workerDeadline) throw new IllegalStateException("Native worker timed out");
                Thread.sleep(1);
            }
            if (nativeThreads.get() == 0) throw new IllegalStateException("SDK did not use the native thread factory");
            System.out.println("SDK 2 native thread factory example PASS: " + nativeThreads.get() + " threads, worker=42");
        } finally { platform.removeImageSource("example-image"); }
    }

    private static void fillImage(net.gamatron.ujr.api.bitmap.UltralightBitmap bitmap,int argb) {
        try (var lock=bitmap.lockPixels()) {
            var data=lock.asByteBuffer();
            for(int y=0;y<bitmap.height();y++) for(int x=0;x<bitmap.width();x++) {
                int offset=Math.toIntExact(y*bitmap.rowBytes()+x*4);
                data.put(offset,(byte)argb); data.put(offset+1,(byte)(argb>>>8)); data.put(offset+2,(byte)(argb>>>16)); data.put(offset+3,(byte)(argb>>>24));
            }
        }
    }
    private static void checkImagePixel(net.gamatron.ujr.api.UltralightRenderer renderer,net.gamatron.ujr.api.UltralightView view,int expected) throws Exception {
        long deadline=System.nanoTime()+5_000_000_000L;
        do {
            renderer.update(); renderer.refreshDisplay(view.displayId()); renderer.render();
            var surface=view.surface();
            try (var lock=surface.lockPixels()) {
                var data=lock.asByteBuffer(); int offset=Math.toIntExact(8*surface.rowBytes()+8*4);
                int argb=(data.get(offset+3)&255)<<24|(data.get(offset+2)&255)<<16|(data.get(offset+1)&255)<<8|(data.get(offset)&255);
                if(argb==expected) return;
            }
            Thread.sleep(3);
        } while(System.nanoTime()<deadline);
        throw new IllegalStateException("ImageSource framebuffer did not update");
    }

}
