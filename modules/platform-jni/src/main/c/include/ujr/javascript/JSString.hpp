#pragma once

#include <JavaScriptCore/JSStringRef.h>

#include <string>

#include "ujr/util/JniEnv.hpp"
#include "ujr/util/JniRef.hpp"

namespace ujr {
    class JSStringHolder {
    private:
        JSStringRef value;

    public:
        explicit JSStringHolder(JSStringRef value = nullptr) : value(value) {}
        ~JSStringHolder() { if (value) JSStringRelease(value); }
        JSStringHolder(const JSStringHolder &) = delete;
        JSStringHolder &operator=(const JSStringHolder &) = delete;
        JSStringHolder(JSStringHolder &&other) noexcept : value(other.value) { other.value = nullptr; }
        JSStringHolder &operator=(JSStringHolder &&other) noexcept {
            if (this != &other) {
                if (value) JSStringRelease(value);
                value = other.value;
                other.value = nullptr;
            }
            return *this;
        }
        [[nodiscard]] JSStringRef get() const { return value; }
        operator JSStringRef() const { return value; }
    };

    class JSString {
    public:
        explicit JSString() = delete;

        /**
         * Converts a JavaScript string to a Java string.
         *
         * @param env the JNI environment to use
         * @param string the JavaScript string to convert
         * @return the Java string
         */
        static JniLocalRef<jstring> to_java(const JniEnv &env, JSStringRef string);

        /**
         * Converts a JavaScript string to a C++ string.
         *
         * @param string the JavaScript string to convert
         * @return the C++ string
         */
        static std::string to_cpp(JSStringRef string);

        /**
         * Converts a Java string to a JavaScript string.
         *
         * @param env the JNI environment to use
         * @param string the Java string to convert
         * @return the JavaScript string
         */
        static JSStringRef from_java(const JniEnv &env, const JniStrongRef<jstring> &string);
    };
} // namespace ujr
