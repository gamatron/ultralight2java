package net.gamatron.ujr.platform.jni.impl;

import net.gamatron.ujr.api.UltralightView;
import net.gamatron.ujr.api.config.UlViewConfig;
import net.gamatron.ujr.core.platform.abstraction.UlRenderer;
import net.gamatron.ujr.core.platform.abstraction.UlSession;
import net.gamatron.ujr.core.platform.abstraction.UlView;
import net.gamatron.ujr.platform.jni.ffi.NativeAccess;
import net.gamatron.ujr.platform.jni.gc.ObjectCollector;
import net.gamatron.ujr.platform.jni.gc.NativeResource;
import net.gamatron.ujr.core.UltralightJava;

import java.net.InetAddress;
import java.util.Objects;

public class JNIUlRenderer implements UlRenderer, NativeResource {
    @NativeAccess
    private long handle;
    @NativeAccess private long identity;

    @NativeAccess
    private long collector;

    private JNIUlRenderer() {
        throw new RuntimeException("Allocate in native code without calling constructor");
    }

    @Override
    public UlSession createSession(boolean isPersistent, String name) {
        validateNativeResource();
        return nativeCreateSession(isPersistent, name);
    }

    private native JNIUlSession nativeCreateSession(boolean isPersistent, String name);

    @Override
    public UlSession defaultSession() {
        validateNativeResource();
        return nativeDefaultSession();
    }

    private native JNIUlSession nativeDefaultSession();

    @Override
    public UlView createView(int width, int height, UlViewConfig config, UlSession session) {
        validateNativeResource();
        if (session instanceof NativeResource) ((NativeResource) session).validateNativeResource();
        return nativeCreateView(width, height, config, (JNIUlSession) session);
    }

    private native UlView nativeCreateView(int width, int height, UlViewConfig config, JNIUlSession session);

    @Override
    public void update() {
        validateNativeResource();
        nativeUpdate();
    }

    private native void nativeUpdate();

    @Override
    public void render() {
        validateNativeResource();
        nativeRender();
    }

    private native void nativeRender();

    @Override public void refreshDisplay(long displayId) { validateNativeResource(); nativeRefreshDisplay(displayId); }
    private native void nativeRefreshDisplay(long displayId);

    @Override
    public void renderOnly(UltralightView[] views) {
        validateNativeResource();
        JNIUlView[] nativeViews = new JNIUlView[views.length];
        for (int i = 0; i < views.length; i++) {
            nativeViews[i] = (JNIUlView) Objects.requireNonNull(views[i], "views contains null").getImplementation();
            nativeViews[i].validateNativeResource();
        }
        nativeRenderOnly(nativeViews);
    }

    private native void nativeRenderOnly(JNIUlView[] views);

    @Override
    public void purgeMemory() {
        validateNativeResource();
        nativePurgeMemory();
    }

    private native void nativePurgeMemory();

    @Override
    public void logMemoryUsage() {
        validateNativeResource();
        nativeLogMemoryUsage();
    }

    private native void nativeLogMemoryUsage();

    @Override
    public boolean startRemoteInspectorServer(InetAddress address, int port) {
        validateNativeResource();
        return nativeStartRemoteInspectorServer(address.getHostAddress(), port);
    }

    private native boolean nativeStartRemoteInspectorServer(String address, int port);

    @Override
    public void setGamepadDetails(long index, String id, long axisCount, long buttonCount) {
        validateNativeResource();
        nativeSetGamepadDetails(index, id, axisCount, buttonCount);
    }

    private native void nativeSetGamepadDetails(long index, String id, long axisCount, long buttonCount);

    @Override
    public void close() {
        if (collector == 0) return;
        UltralightJava.getActiveInstance().validateThread();
        ObjectCollector.disposeRenderer(this, collector);
    }

    @Override
    public void invalidateNativeResource() {
        handle = 0;
        collector = 0;
    }

    @Override
    public boolean isNativeResourceClosed() {
        return collector == 0;
    }

    @Override public long nativeCollectorHandle() { return collector; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof JNIUlRenderer)) return false;
        JNIUlRenderer that = (JNIUlRenderer) o;
        return identity == that.identity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(identity);
    }
    // BEGIN GENERATED SDK 2 ACCESSORS
    @Override public void refreshDisplay(long displayId, double targetTimestamp) { validateNativeResource(); nativeSdk2RefreshDisplay(displayId, targetTimestamp); }
    private native void nativeSdk2RefreshDisplay(long displayId, double targetTimestamp);
    @Override public void setDisplayRefreshRate(long displayId, double rate) { validateNativeResource(); nativeSdk2SetDisplayRefreshRate(displayId, rate); }
    private native void nativeSdk2SetDisplayRefreshRate(long displayId, double rate);
    @Override public double displayRefreshRate(long displayId) { validateNativeResource(); return nativeSdk2DisplayRefreshRate(displayId); }
    private native double nativeSdk2DisplayRefreshRate(long displayId);
    @Override public void setDisplayUsesCustomClock(long displayId, boolean enabled) { validateNativeResource(); nativeSdk2SetDisplayUsesCustomClock(displayId, enabled); }
    private native void nativeSdk2SetDisplayUsesCustomClock(long displayId, boolean enabled);
    @Override public boolean displayUsesCustomClock(long displayId) { validateNativeResource(); return nativeSdk2DisplayUsesCustomClock(displayId); }
    private native boolean nativeSdk2DisplayUsesCustomClock(long displayId);
    @Override public String getMemoryUsage() { validateNativeResource(); return nativeSdk2GetMemoryUsage(); }
    private native String nativeSdk2GetMemoryUsage();
    @Override public void setSystemColorScheme(net.gamatron.ujr.api.config.UlColorScheme scheme) { validateNativeResource(); nativeSdk2SetSystemColorScheme(java.util.Objects.requireNonNull(scheme).ordinal()); }
    private native void nativeSdk2SetSystemColorScheme(int scheme);
    @Override public net.gamatron.ujr.api.config.UlColorScheme systemColorScheme() { validateNativeResource(); return net.gamatron.ujr.api.config.UlColorScheme.values()[nativeSdk2SystemColorScheme()]; }
    private native int nativeSdk2SystemColorScheme();
    @Override public void recycle(net.gamatron.ujr.api.config.UlRecycleMode mode, net.gamatron.ujr.api.config.UlCodeDropMode code) { validateNativeResource(); nativeSdk2Recycle(java.util.Objects.requireNonNull(mode).ordinal(), java.util.Objects.requireNonNull(code).ordinal()); }
    private native void nativeSdk2Recycle(int mode, int code);
    @Override public void collectNow(net.gamatron.ujr.api.config.UlCodeDropMode code, boolean sync) { validateNativeResource(); nativeSdk2CollectNow(java.util.Objects.requireNonNull(code).ordinal(), sync); }
    private native void nativeSdk2CollectNow(int code, boolean sync);
    @Override public boolean beginRenderTrace(String path, boolean verbose) { validateNativeResource(); return nativeSdk2BeginRenderTrace(path, verbose); }
    private native boolean nativeSdk2BeginRenderTrace(String path, boolean verbose);
    @Override public void endRenderTrace() { validateNativeResource(); nativeSdk2EndRenderTrace(); }
    private native void nativeSdk2EndRenderTrace();
    @Override public boolean isRenderTraceActive() { validateNativeResource(); return nativeSdk2IsRenderTraceActive(); }
    private native boolean nativeSdk2IsRenderTraceActive();
    @Override public void setMockScrollbarsEnabled(boolean enabled) { validateNativeResource(); nativeSdk2SetMockScrollbarsEnabled(enabled); }
    private native void nativeSdk2SetMockScrollbarsEnabled(boolean enabled);
    @Override public void setAllowAnySSLCertificate(boolean allow) { validateNativeResource(); nativeSdk2SetAllowAnySSLCertificate(allow); }
    private native void nativeSdk2SetAllowAnySSLCertificate(boolean allow);
    @Override public String getHeapDiagnostics() { validateNativeResource(); return nativeSdk2GetHeapDiagnostics(); }
    private native String nativeSdk2GetHeapDiagnostics();
    @Override public String dumpHeapSnapshot(String path) { validateNativeResource(); return nativeSdk2DumpHeapSnapshot(path); }
    private native String nativeSdk2DumpHeapSnapshot(String path);
    // END GENERATED SDK 2 ACCESSORS
}
