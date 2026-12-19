package com.ravel.storage.infrastructure;

import com.ravel.storage.application.StorageDeletionTask;
import com.ravel.storage.config.StorageProperties;
import com.ravel.storage.port.ObjectStorageClient;
import com.ravel.storage.port.StorageDeletionTaskRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.*;

class StorageDeletionWorkerTest {
    @Test
    void failedDeletionIsRecordedForRetryAndDeadLetterThreshold() {
        StorageDeletionTaskRepository tasks = mock(StorageDeletionTaskRepository.class);
        ObjectStorageClient storage = mock(ObjectStorageClient.class);
        StorageProperties properties = new StorageProperties();
        properties.setDeletionWorkerBatchSize(10);
        properties.setDeletionWorkerMaxAttempts(3);
        StorageDeletionTask task = new StorageDeletionTask("task-1", "demo", "file-1", "demo/file-1/a.pdf", 2, Instant.now());
        when(tasks.claimPending(10)).thenReturn(List.of(task));
        doThrow(new IllegalStateException("MinIO unavailable")).when(storage).delete(task.objectKey());

        new StorageDeletionWorker(tasks, storage, properties).deleteObjects();

        verify(tasks).markFailed("task-1", "MinIO unavailable", 3);
        verify(tasks, never()).markCompleted(anyString());
    }
}
