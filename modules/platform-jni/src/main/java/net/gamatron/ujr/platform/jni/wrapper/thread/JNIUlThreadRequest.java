package net.gamatron.ujr.platform.jni.wrapper.thread;
import net.gamatron.ujr.api.thread.*;
/** Scoped native request; native state independently records successful starts. */
public final class JNIUlThreadRequest extends UlThreadRequest {
    private volatile long handle;
    private final Thread owner = Thread.currentThread();
    private final String name;
    private final UlThreadType type;
    private volatile UlCreatedThread created;
    JNIUlThreadRequest(long handle, String name, int type) { this.handle = handle; this.name = name; this.type = UlThreadType.values()[type]; }
    void expire() { handle = 0; }
    public String name() { return name; }
    public UlThreadType type() { return type; }
    public boolean isActive() { return handle != 0; }
    public UlCreatedThread createdThread() { return created; }
    public UlCreatedThread startNativeThread(String name) {
        if (Thread.currentThread() != owner) throw new IllegalStateException("Thread creation requires the factory callback thread");
        long value = handle; if (value == 0) throw new IllegalStateException("Thread request expired");
        if (created != null) throw new IllegalStateException("Thread request already started");
        if (name != null && name.indexOf(0) >= 0) throw new IllegalArgumentException("Embedded NUL in thread name");
        long[] result = nativeStart(value, name);
        created = new UlCreatedThread(result[0], result[1]); return created;
    }
    private static native long[] nativeStart(long request, String name);
}
