package com.ravel.storage.port;

import com.ravel.storage.domain.ManagedFile;

import java.util.List;
import java.util.Optional;

public interface StorageFileRepository {
    ManagedFile save(ManagedFile file);
    List<ManagedFile> findActiveByTenant(String tenantId);
    Optional<ManagedFile> findActiveById(String tenantId, String fileId);
    void markDeleted(ManagedFile file);
}
