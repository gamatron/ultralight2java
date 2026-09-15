package net.gamatron.ujr.core.platform.abstraction.javascript;

public interface JSCJSGlobalContextFactory {
    JSCJSGlobalContext create(JSCJSClass globalObjectClass);

    JSCJSGlobalContext createInGroup(JSCJSContextGroup group, JSCJSClass globalObjectClass);
}
