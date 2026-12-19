package com.ravel.storage.application;

import com.ravel.storage.domain.ManagedFile;

import java.time.Instant;

public record StorageFileView(String id, String name, String objectKey, String contentType, long size,
                              Instant uploadedAt, String uploadedBy, String status) {
    public static StorageFileView from(ManagedFile file) {
        return new StorageFileView(file.id(), file.name(), file.objectKey(), file.contentType(), file.size(),
                file.uploadedAt(), file.uploadedBy(), file.status().name());
    }
}
