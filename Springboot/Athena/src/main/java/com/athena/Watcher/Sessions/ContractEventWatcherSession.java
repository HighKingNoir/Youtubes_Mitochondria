package com.athena.Watcher.Sessions;


import com.athena.Watcher.WatcherSession;
import io.reactivex.disposables.Disposable;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ContractEventWatcherSession implements WatcherSession {
    private final Disposable disposable;

    @Override
    public void close() {
        if (disposable != null && !disposable.isDisposed()) {
            disposable.dispose();
        }
    }
}