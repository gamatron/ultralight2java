package net.gamatron.ujr.platform.ffm;

import java.lang.foreign.MemorySegment;
import net.gamatron.ujr.core.util.RendererCallbackScope;

import static net.gamatron.ujr.platform.ffm.Native.*;

abstract class Resource implements AutoCloseable {
    final Platform platform;
    private MemorySegment pointer;
    private final String destroy;

    Resource(Platform platform, MemorySegment pointer, String destroy) {
        this.platform = platform;
        if (pointer.address() == 0) throw new IllegalStateException("SDK returned a null " + getClass().getSimpleName());
        this.pointer = pointer;
        this.destroy = destroy;
    }

    final MemorySegment handle() {
        platform.check();
        if (pointer.address() == 0) throw new IllegalStateException("Resource closed");
        return pointer;
    }

    void beforeDestroy() {}
    void afterDestroy() {}

    @Override public final void close() {
        RendererCallbackScope.checkCanDestroy();
        if (pointer.address() == 0) return;
        var value = handle();
        beforeDestroy();
        pointer = NULL;
        if (destroy != null) run(destroy, value);
        afterDestroy();
    }
}
