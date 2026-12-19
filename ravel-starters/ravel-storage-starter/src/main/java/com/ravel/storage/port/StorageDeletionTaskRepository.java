package com.ravel.storage.port;

import com.ravel.storage.application.StorageDeletionTask;

import java.util.List;

public interface StorageDeletionTaskRepository {
    void enqueue(StorageDeletionTask task);
    List<StorageDeletionTask> claimPending(int limit);
    void markCompleted(String taskId);
    void markFailed(String taskId, String error, int maxAttempts);
}
