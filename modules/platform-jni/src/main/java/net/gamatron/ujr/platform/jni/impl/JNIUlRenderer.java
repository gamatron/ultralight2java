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
}
