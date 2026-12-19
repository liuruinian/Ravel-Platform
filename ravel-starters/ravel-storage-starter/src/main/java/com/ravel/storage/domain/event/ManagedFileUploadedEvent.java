package com.ravel.storage.domain.event;

import com.ravel.storage.domain.ManagedFile;

import java.time.Instant;

public record ManagedFileUploadedEvent(String tenantId, String fileId, String objectKey, Instant occurredAt) {
    public static ManagedFileUploadedEvent from(ManagedFile file, Instant occurredAt) {
        return new ManagedFileUploadedEvent(file.tenantId(), file.id(), file.objectKey(), occurredAt);
    }

    public String eventType() {
        return "StorageFileUploaded";
    }

    public String payload() {
        return "{\"fileId\":\"" + escape(fileId) + "\",\"objectKey\":\"" + escape(objectKey) + "\"}";
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
