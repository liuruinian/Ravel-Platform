package com.ravel.storage.domain.event;

import com.ravel.storage.domain.ManagedFile;

import java.time.Instant;

public record ManagedFileDeletionRequestedEvent(String tenantId, String fileId, String objectKey, Instant occurredAt) {
    public static ManagedFileDeletionRequestedEvent from(ManagedFile file, Instant occurredAt) {
        return new ManagedFileDeletionRequestedEvent(file.tenantId(), file.id(), file.objectKey(), occurredAt);
    }

    public String eventType() {
        return "StorageFileDeletionRequested";
    }

    public String payload() {
        return "{\"fileId\":\"" + escape(fileId) + "\",\"objectKey\":\"" + escape(objectKey) + "\"}";
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
