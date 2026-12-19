package com.ravel.system.domain.file;

import java.time.Instant;

/** Tenant-owned file metadata aggregate. Binary content is accessed through ObjectStorage. */
public final class FileAsset {
    private final String id;
    private final String tenantId;
    private final String name;
    private final String objectKey;
    private final String contentType;
    private final long size;
    private final String uploadedBy;
    private final Instant uploadedAt;
    private FileAssetStatus status;

    private FileAsset(String id, String tenantId, String name, String objectKey, String contentType,
                      long size, String uploadedBy, Instant uploadedAt, FileAssetStatus status) {
        this.id = id;
        this.tenantId = tenantId;
        this.name = name;
        this.objectKey = objectKey;
        this.contentType = contentType;
        this.size = size;
        this.uploadedBy = uploadedBy;
        this.uploadedAt = uploadedAt;
        this.status = status;
    }

    public static FileAsset uploaded(String id, String tenantId, String name, String objectKey,
                                     String contentType, long size, String uploadedBy, Instant uploadedAt) {
        if (tenantId == null || tenantId.isBlank()) throw new IllegalArgumentException("Tenant is required");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("File name is required");
        if (objectKey == null || objectKey.isBlank()) throw new IllegalArgumentException("Object key is required");
        if (size < 0) throw new IllegalArgumentException("File size cannot be negative");
        return new FileAsset(id, tenantId, name, objectKey, contentType, size, uploadedBy,
                uploadedAt == null ? Instant.now() : uploadedAt, FileAssetStatus.ACTIVE);
    }

    public static FileAsset restore(String id, String tenantId, String name, String objectKey,
                                    String contentType, long size, String uploadedBy, Instant uploadedAt,
                                    FileAssetStatus status) {
        return new FileAsset(id, tenantId, name, objectKey, contentType, size, uploadedBy, uploadedAt, status);
    }

    public void delete() {
        if (status == FileAssetStatus.DELETED) throw new IllegalStateException("File asset is already deleted");
        status = FileAssetStatus.DELETED;
    }

    public String id() { return id; }
    public String tenantId() { return tenantId; }
    public String name() { return name; }
    public String objectKey() { return objectKey; }
    public String contentType() { return contentType; }
    public long size() { return size; }
    public String uploadedBy() { return uploadedBy; }
    public Instant uploadedAt() { return uploadedAt; }
    public FileAssetStatus status() { return status; }
}
