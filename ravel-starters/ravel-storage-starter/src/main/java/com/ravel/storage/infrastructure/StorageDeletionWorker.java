package com.ravel.storage.infrastructure;

import com.ravel.storage.application.StorageDeletionTask;
import com.ravel.storage.config.StorageProperties;
import com.ravel.storage.port.ObjectStorageClient;
import com.ravel.storage.port.StorageDeletionTaskRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public class StorageDeletionWorker {
    private final StorageDeletionTaskRepository tasks;
    private final ObjectStorageClient storage;
    private final StorageProperties properties;

    public StorageDeletionWorker(StorageDeletionTaskRepository tasks, ObjectStorageClient storage, StorageProperties properties) {
        this.tasks = tasks; this.storage = storage; this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${ravel.storage.deletion-worker-delay-ms:5000}")
    @Transactional
    public void deleteObjects() {
        List<StorageDeletionTask> pending = tasks.claimPending(properties.getDeletionWorkerBatchSize());
        for (StorageDeletionTask task : pending) {
            try {
                storage.delete(task.objectKey());
                tasks.markCompleted(task.id());
            } catch (RuntimeException exception) {
                tasks.markFailed(task.id(), safeMessage(exception), properties.getDeletionWorkerMaxAttempts());
            }
        }
    }

    private String safeMessage(RuntimeException exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) return exception.getClass().getName();
        return message.length() > 4000 ? message.substring(0, 4000) : message;
    }
}
