package com.ravel.storage.port;

import com.ravel.storage.application.StorageOutboxEvent;

public interface StorageOutboxEventPublisher {
    void publish(StorageOutboxEvent event);
}
