package com.jvengine.core;

import org.slf4j.LoggerFactory;

public final class Logger {

    private final org.slf4j.Logger delegate;

    private Logger(org.slf4j.Logger delegate) {
        this.delegate = delegate;
    }

    public static Logger create(Class<?> clazz) {
        return new Logger(LoggerFactory.getLogger(clazz));
    }

    public static Logger create(String name) {
        return new Logger(LoggerFactory.getLogger(name));
    }

    public void info(String msg, Object... args) {
        delegate.info(msg, args);
    }

    public void debug(String msg, Object... args) {
        delegate.debug(msg, args);
    }

    public void warn(String msg, Object... args) {
        delegate.warn(msg, args);
    }

    public void error(String msg, Object... args) {
        delegate.error(msg, args);
    }

    public void error(String msg, Throwable t) {
        delegate.error(msg, t);
    }
}
