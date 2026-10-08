package net.gamatron.ujr.api.thread;
/** Borrowed SDK request. Start only once, on the factory callback's thread, before it returns.
 * Name/type/created metadata remain readable afterwards; entry-point/data pointers never escape. */
public abstract class UlThreadRequest {
    public abstract String name();
    public abstract UlThreadType type();
    public abstract boolean isActive();
    public abstract UlCreatedThread createdThread();
    public final UlCreatedThread startNativeThread() { return startNativeThread(name()); }
    /** Uses the platform's native joinable thread primitive. A null name leaves OS naming alone. */
    public abstract UlCreatedThread startNativeThread(String name);
}
