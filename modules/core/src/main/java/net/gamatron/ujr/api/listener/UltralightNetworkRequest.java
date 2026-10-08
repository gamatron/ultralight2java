package net.gamatron.ujr.api.listener;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/** Copied request metadata. TLS pin changes are restricted to the callback;
 * metadata snapshots can be kept afterward. Pins use the SDK/cURL sha256// syntax.
 */
public final class UltralightNetworkRequest {
    private final String url, host, protocol, method, origin, userAgent;
    private final BooleanSupplier active;
    private final Thread owner = Thread.currentThread();
    private String pinnedPublicKey;
    public UltralightNetworkRequest(String url, String host, String protocol, String method,
                                   String origin, String userAgent, BooleanSupplier active) {
        this.url = url; this.host = host; this.protocol = protocol; this.method = method;
        this.origin = origin; this.userAgent = userAgent; this.active = Objects.requireNonNull(active);
    }
    public String url() { return url; }
    public String urlHost() { return host; }
    public String urlProtocol() { return protocol; }
    public String httpMethod() { return method; }
    public String httpOrigin() { return origin; }
    public String httpUserAgent() { return userAgent; }
    public void enforcePinnedPublicKey(String publicKey) {
        if (Thread.currentThread() != owner || !active.getAsBoolean()) throw new IllegalStateException("Network request callback expired or used on another thread");
        pinnedPublicKey = Objects.requireNonNull(publicKey);
    }
    /** Internal result consumed by the native listener after callback return. */
    public String pinnedPublicKey() { return pinnedPublicKey; }
}
