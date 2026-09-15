package net.gamatron.ujr.core.platform.abstraction.javascript;

public interface JSCJSGlobalContext extends JSCJSContext, AutoCloseable {
    void setName(String name);

    String getName();

    @Override
    void close();
}
