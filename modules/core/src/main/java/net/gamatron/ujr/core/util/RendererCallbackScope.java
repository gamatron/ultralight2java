package net.gamatron.ujr.core.util;
/** Internal guard for SDK callbacks whose renderer/listener must outlive the callback. */
public final class RendererCallbackScope {
    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);
    private RendererCallbackScope() {}
    public static void enter() { DEPTH.set(DEPTH.get() + 1); }
    public static void leave() { int value = DEPTH.get() - 1; if (value == 0) DEPTH.remove(); else DEPTH.set(value); }
    public static void checkCanDestroy() {
        if (DEPTH.get() != 0) throw new IllegalStateException("Cannot destroy SDK resources or replace callback services inside a protected SDK callback");
    }
}
