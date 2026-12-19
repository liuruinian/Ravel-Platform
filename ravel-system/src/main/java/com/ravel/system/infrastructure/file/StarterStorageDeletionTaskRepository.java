package com.ravel.system.infrastructure.file;

import com.ravel.storage.application.StorageDeletionTask;
import com.ravel.storage.port.StorageDeletionTaskRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public class StarterStorageDeletionTaskRepository implements StorageDeletionTaskRepository {
    private final StorageDeletionTaskMapper tasks;

    public StarterStorageDeletionTaskRepository(StorageDeletionTaskMapper tasks) {
        this.tasks = tasks;
    }

    @Override
    public void enqueue(StorageDeletionTask task) {
        StorageDeletionTaskPO po = new StorageDeletionTaskPO();
        po.setId(task.id());
        po.setTenantId(task.tenantId());
        po.setFileId(task.fileId());
        po.setObjectKey(task.objectKey());
        po.setStatus("NEW");
        po.setAttemptCount(task.attemptCount());
        po.setCreatedAt(task.createdAt());
        tasks.insert(po);
    }

    @Override
    @Transactional
    public List<StorageDeletionTask> claimPending(int limit) {
        return tasks.selectClaimable(limit).stream()
                .filter(po -> tasks.claim(po.getId()) == 1)
                .map(this::toTask)
                .toList();
    }

    @Override
    public void markCompleted(String taskId) {
        tasks.markCompleted(taskId);
    }

    @Override
    public void markFailed(String taskId, String error, int maxAttempts) {
        tasks.markFailed(taskId, error, maxAttempts);
        tasks.copyToDeadLetter(taskId);
    }

    private StorageDeletionTask toTask(StorageDeletionTaskPO po) {
        return new StorageDeletionTask(po.getId(), po.getTenantId(), po.getFileId(), po.getObjectKey(),
                po.getAttemptCount() == null ? 0 : po.getAttemptCount(), po.getCreatedAt());
    }
}
