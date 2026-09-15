package net.gamatron.ujr.core.platform.abstraction.javascript;

public interface JSCJSGlobalContext extends JSCJSContext {
    void setName(String name);

    String getName();
}
