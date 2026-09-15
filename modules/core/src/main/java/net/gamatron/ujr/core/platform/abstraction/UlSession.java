package net.gamatron.ujr.core.platform.abstraction;

public interface UlSession extends AutoCloseable {
    boolean isPersistent();

    String name();

    long id();

    String diskPath();

    @Override
    void close();
}
