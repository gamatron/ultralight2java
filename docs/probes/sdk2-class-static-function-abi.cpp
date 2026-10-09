// Standalone SDK 2.0.0-beta.2 ABI diagnostic; no JNI or Java binding.
// Run once without arguments (automatic prototype), once with "close noauto".
// The Ex callback intentionally prints the received registers without using
// invalid Ex arguments. Automatic prototypes currently supply the legacy ABI.
#include <JavaScriptCore/JavaScript.h>
#include <cstdio>
#include <cstdlib>

JSClassRef expected_class;
JSValueRef callback(JSContextRef context, JSClassRef cls, JSStringRef name, JSObjectRef function, JSObjectRef self,
                    size_t count, const JSValueRef[], JSValueRef *) {
    std::fprintf(stderr, "NATIVE callback cls=%p metadata=%p name=%p\n", static_cast<void *>(cls), cls == expected_class ? JSClassGetPrivate(cls) : nullptr, static_cast<void *>(name));
    std::fprintf(stderr, "NATIVE Ex fields function=%p self=%p count=%zu\n", static_cast<void *>(function), static_cast<void *>(self), count);
    return JSValueMakeNumber(context, 42);
}
int main(int argc, char **) {
    int metadata = 42;
    JSStaticFunctionEx functions[] = {{"answer", callback, kJSPropertyAttributeNone}, {nullptr, nullptr, 0}};
    JSClassDefinition definition = kJSClassDefinitionEmpty;
    definition.version = 1000;
    if (argc > 2) definition.attributes = kJSClassAttributeNoAutomaticPrototype;
    definition.className = "NativeProbe";
    definition.privateData = &metadata;
    definition.staticFunctionsEx = functions;
    auto cls = JSClassCreate(&definition);
    expected_class = cls;
    std::fprintf(stderr, "NATIVE original cls=%p metadata=%p\n", static_cast<void *>(cls), JSClassGetPrivate(cls));
    auto context = JSGlobalContextCreate(nullptr);
    auto object = JSObjectMake(context, cls, nullptr);
    auto name = JSStringCreateWithUTF8CString("answer");
    JSValueRef exception = nullptr;
    auto value = JSObjectGetProperty(context, object, name, &exception);
    JSStringRelease(name);
    std::fprintf(stderr, "NATIVE got function, close=%d\n", argc > 1);
    if (argc > 1) JSClassRelease(cls);
    auto function = JSValueToObject(context, value, &exception);
    auto result = JSObjectCallAsFunction(context, function, object, 0, nullptr, &exception);
    if (exception) { std::fprintf(stderr, "NATIVE exception\n"); return 2; }
    std::fprintf(stderr, "NATIVE result=%g\n", JSValueToNumber(context, result, nullptr));
    JSGlobalContextRelease(context);
    if (argc <= 1) JSClassRelease(cls);
    return 0;
}
