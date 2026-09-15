package net.gamatron.ujr.core.platform.abstraction.javascript;

public interface JSCJSContextGroup extends AutoCloseable {
    @Override
    void close();
}
