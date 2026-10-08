#pragma once
#include <Ultralight/platform/Thread.h>
#include <string>
namespace ujr {
struct NativeThreadRequest {
    ultralight::ThreadEntryPoint entry;
    void* data;
    ultralight::CreateThreadResult result{};
    bool started = false;
    void start(std::string name);
};
}
