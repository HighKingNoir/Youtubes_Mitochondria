package com.athena.Watcher;



public interface WatcherSession extends AutoCloseable {
    @Override
    void close();
}

