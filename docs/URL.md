# SDK 2 URL bindings

`UltralightURL` exposes every export in `CAPI_URL.h` (35/35; see
`URL_BINDING_COVERAGE.txt`). Factories use the active platform provider. Create
and use URLs on their acquiring thread; initialize the renderer before parsing
internationalized host names. URLs are independent of page/navigation lifetime.

Each URL owns its native handle. Use try-with-resources, including invalid parse
results. `copy()` and `resolve()` return independent owning handles. Getters copy
and destroy the SDK's returned strings. A Cleaner is a fallback; explicit close
is preferred. Closed handles and cross-thread operations fail before SDK access.
`sameAddress(other)` compares SDK canonical serialization without changing Java
Object identity/equality semantics. Null inputs are rejected; ports accept only
0..65535. `setScheme` reports rejected schemes without replacing the old scheme.

`getQuery()` exposes encoded text; `getQueryParameter()` returns the first
form-decoded value or an empty string when absent. Use `hasQueryParameter()` to
distinguish absence from an empty value. `appendQueryParameter()` performs form
encoding (spaces become +). `setQuery()` accepts raw query text. Default ports
are omitted. Opaque origins serialize as `null`.

Embedded NUL followed by more text is preserved, including form and component
encoding/decoding. A trailing NUL is rejected before native conversion. SDK
2.0.0-beta.2 String16 and ULString containers strip trailing NUL even when given
an explicit length; a standalone C API reproducer confirms both the preserved
middle NUL and stripped trailing NUL (build/sdk2-url-nul-native-probe.log).
Percent-encoded input follows SDK semantics, including this string-container
limitation when decoding to a result ending in NUL. The Windows beta import
library lacks the declared `ulCreateStringUTF16` export, so the adapter uses
`ulCreateStringUTF8` with explicit lengths.

```java
try (var base = UltralightURL.parse("https://example.com/docs/index.html");
     var search = base.resolve("../search")) {
    search.appendQueryParameter("q", "Java & SDK 2");
    view.loadURL(search.getString());
}
```

The existing DOM test fixture exercises all operations after renderer
initialization, including IDN, supplementary Unicode, invalid/empty parsing,
canonicalization, query duplicates, copy independence, ports, credentials,
mutation, file path round trips, opaque origins, embedded NUL round trips, trailing-NUL rejection and handle/thread
checks. The page JavaScript example resolves a URL, adds a Unicode search query
and publishes it through JSAPI.
