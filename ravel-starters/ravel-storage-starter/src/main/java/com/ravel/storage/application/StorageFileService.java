package com.ravel.storage.application;

import com.ravel.security.context.TenantContext;
import com.ravel.storage.config.StorageProperties;
import com.ravel.storage.domain.ManagedFile;
import com.ravel.storage.domain.event.ManagedFileDeletionRequestedEvent;
import com.ravel.storage.domain.event.ManagedFileUploadedEvent;
import com.ravel.storage.port.*;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class StorageFileService {
    private final StorageFileRepository files;
    private final StorageDeletionTaskRepository deletionTasks;
    private final StorageOutboxEventPublisher events;
    private final ObjectStorageClient storage;
    private final VirusScanner virusScanner;
    private final StorageProperties properties;

    public StorageFileService(StorageFileRepository files, StorageDeletionTaskRepository deletionTasks,
                              StorageOutboxEventPublisher events, ObjectStorageClient storage,
                              VirusScanner virusScanner, StorageProperties properties) {
        this.files = files; this.deletionTasks = deletionTasks; this.events = events; this.storage = storage;
        this.virusScanner = virusScanner; this.properties = properties;
    }

    @Transactional
    public StorageFileView upload(StorageUploadCommand command) {
        StoragePolicyValidator.validate(command, properties);
        String tenantId = TenantContext.requireTenantId();
        String fileId = UUID.randomUUID().toString();
        String safeName = safeName(command.fileName());
        String objectKey = tenantId + "/" + fileId + "/" + safeName;
        try (InputStream scanStream = command.content().get()) {
            VirusScanResult scan = virusScanner.scan(scanStream, command.fileName(), command.contentType(), command.size());
            if (!scan.clean()) throw new IllegalArgumentException("Virus scan rejected the file: " + scan.message());
        } catch (Exception exception) {
            if (exception instanceof IllegalArgumentException illegalArgumentException) throw illegalArgumentException;
            throw new IllegalStateException("Unable to scan file", exception);
        }
        ManagedFile file = ManagedFile.uploaded(fileId, tenantId, command.fileName(), objectKey, command.contentType(),
                command.size(), command.uploadedBy(), Instant.now());
        try (InputStream content = command.content().get()) {
            storage.put(objectKey, command.contentType(), command.size(), content);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to store file object", exception);
        }
        registerRollbackCompensation(objectKey);
        try {
            files.save(file);
            ManagedFileUploadedEvent domainEvent = ManagedFileUploadedEvent.from(file, Instant.now());
            events.publish(new StorageOutboxEvent(UUID.randomUUID().toString(), domainEvent.tenantId(), "ManagedFile",
                    domainEvent.fileId(), domainEvent.eventType(), domainEvent.payload(), domainEvent.occurredAt()));
        } catch (RuntimeException exception) {
            try {
                storage.delete(objectKey);
            } catch (RuntimeException compensationFailure) {
                exception.addSuppressed(compensationFailure);
            }
            throw exception;
        }
        return StorageFileView.from(file);
    }

    public List<StorageFileView> list() {
        return files.findActiveByTenant(TenantContext.requireTenantId()).stream().map(StorageFileView::from).toList();
    }

    @Transactional
    public void delete(String fileId) {
        String tenantId = TenantContext.requireTenantId();
        ManagedFile file = files.findActiveById(tenantId, fileId).orElseThrow(() -> new IllegalArgumentException("File asset not found"));
        file.assertBelongsToTenant(tenantId);
        file.markDeleted();
        files.markDeleted(file);
        deletionTasks.enqueue(new StorageDeletionTask(UUID.randomUUID().toString(), tenantId, file.id(), file.objectKey(), 0, Instant.now()));
        ManagedFileDeletionRequestedEvent domainEvent = ManagedFileDeletionRequestedEvent.from(file, Instant.now());
        events.publish(new StorageOutboxEvent(UUID.randomUUID().toString(), domainEvent.tenantId(), "ManagedFile",
                domainEvent.fileId(), domainEvent.eventType(), domainEvent.payload(), domainEvent.occurredAt()));
    }

    public StorageDownloadUrlView downloadUrl(String fileId) {
        ManagedFile file = files.findActiveById(TenantContext.requireTenantId(), fileId).orElseThrow(() -> new IllegalArgumentException("File asset not found"));
        long seconds = Math.max(1, properties.getDownloadUrlTtl().toSeconds());
        return new StorageDownloadUrlView(file.id(), storage.presignGet(file.objectKey(), properties.getDownloadUrlTtl()), seconds);
    }

    private void registerRollbackCompensation(String objectKey) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    try {
                        storage.delete(objectKey);
                    } catch (RuntimeException ignored) {
                        // The object remains observable through operational logs and can be reconciled later.
                    }
                }
            }
        });
    }

    private String safeName(String name) {
        String normalized = name.replace('\\', '/');
        int slash = normalized.lastIndexOf('/');
        String base = slash >= 0 ? normalized.substring(slash + 1) : normalized;
        return base.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
