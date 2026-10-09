// SDK-only Linux beta.2 initialization-order diagnostic; expected native crash.
#include <JavaScriptCore/JavaScript.h>
#include <Ultralight/Ultralight.h>
#include <AppCore/Platform.h>
#include <cstdio>
int main() {
    std::fprintf(stderr, "SDK create/destroy raw context\n");
    auto context = JSGlobalContextCreate(nullptr);
    JSGlobalContextRelease(context);
    auto &platform = ultralight::Platform::instance();
    ultralight::Config config; config.resource_path_prefix = "sdk/resources/";
    platform.set_config(config);
    platform.set_file_system(ultralight::GetPlatformFileSystem("."));
    platform.set_font_loader(ultralight::GetPlatformFontLoader());
    std::fprintf(stderr, "SDK create renderer\n");
    auto renderer = ultralight::Renderer::Create();
    std::fprintf(stderr, "SDK renderer created\n");
}
