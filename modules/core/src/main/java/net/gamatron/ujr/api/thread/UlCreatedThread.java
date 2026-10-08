package net.gamatron.ujr.api.thread;
/** Copied metadata. The SDK owns and joins/closes the native handle; Java must not close it. */
public record UlCreatedThread(long id, long handle) {
    public UlCreatedThread {
        if (id <= 0 || id > 0xffff_ffffL || handle == 0) throw new IllegalArgumentException("Invalid native thread result");
    }
}
