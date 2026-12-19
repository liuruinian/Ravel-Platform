package com.ravel.storage.domain;

import java.time.Instant;

public final class ManagedFile {
    private final String id;
    private final String tenantId;
    private final String name;
    private final String objectKey;
    private final String contentType;
    private final long size;
    private final String uploadedBy;
    private final Instant uploadedAt;
    private ManagedFileStatus status;

    private ManagedFile(String id, String tenantId, String name, String objectKey, String contentType, long size,
                        String uploadedBy, Instant uploadedAt, ManagedFileStatus status) {
        this.id = id; this.tenantId = tenantId; this.name = name; this.objectKey = objectKey; this.contentType = contentType;
        this.size = size; this.uploadedBy = uploadedBy; this.uploadedAt = uploadedAt; this.status = status;
    }

    public static ManagedFile uploaded(String id, String tenantId, String name, String objectKey, String contentType,
                                       long size, String uploadedBy, Instant uploadedAt) {
        if (tenantId == null || tenantId.isBlank()) throw new IllegalArgumentException("Tenant is required");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("File name is required");
        if (objectKey == null || objectKey.isBlank()) throw new IllegalArgumentException("Object key is required");
        if (size < 0) throw new IllegalArgumentException("File size cannot be negative");
        return new ManagedFile(id, tenantId, name, objectKey, contentType, size, uploadedBy,
                uploadedAt == null ? Instant.now() : uploadedAt, ManagedFileStatus.ACTIVE);
    }

    public static ManagedFile restore(String id, String tenantId, String name, String objectKey, String contentType,
                                      long size, String uploadedBy, Instant uploadedAt, ManagedFileStatus status) {
        return new ManagedFile(id, tenantId, name, objectKey, contentType, size, uploadedBy, uploadedAt, status);
    }

    public void markDeleted() {
        if (status == ManagedFileStatus.DELETED) throw new IllegalStateException("File is already deleted");
        status = ManagedFileStatus.DELETED;
    }

    public void assertBelongsToTenant(String currentTenantId) {
        if (currentTenantId == null || !tenantId.equals(currentTenantId)) {
            throw new IllegalStateException("File does not belong to the current tenant");
        }
    }

    public String id() { return id; } public String tenantId() { return tenantId; } public String name() { return name; }
    public String objectKey() { return objectKey; } public String contentType() { return contentType; } public long size() { return size; }
    public String uploadedBy() { return uploadedBy; } public Instant uploadedAt() { return uploadedAt; } public ManagedFileStatus status() { return status; }
}
