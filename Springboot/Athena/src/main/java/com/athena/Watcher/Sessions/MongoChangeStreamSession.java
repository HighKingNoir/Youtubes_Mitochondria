package com.athena.Watcher.Sessions;


import com.athena.Watcher.WatcherSession;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class MongoChangeStreamSession implements WatcherSession {
    private final Thread thread;

    @Override
    public void close() {
        thread.interrupt();
    }
}
