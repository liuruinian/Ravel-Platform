package com.ravel.system.infrastructure.file;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ravel.storage.domain.ManagedFile;
import com.ravel.storage.domain.ManagedFileStatus;
import com.ravel.storage.port.StorageFileRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Bridges the storage starter port to the system service write model. */
@Repository
public class StarterStorageFileRepository implements StorageFileRepository {
    private final FileAssetMapper files;

    public StarterStorageFileRepository(FileAssetMapper files) {
        this.files = files;
    }

    @Override
    public ManagedFile save(ManagedFile file) {
        files.insert(toPo(file));
        return file;
    }

    @Override
    public List<ManagedFile> findActiveByTenant(String tenantId) {
        return files.findActiveByTenant(tenantId).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<ManagedFile> findActiveById(String tenantId, String fileId) {
        FileAssetPO po = files.selectOne(new LambdaQueryWrapper<FileAssetPO>()
                .eq(FileAssetPO::getId, fileId)
                .eq(FileAssetPO::getTenantId, tenantId)
                .eq(FileAssetPO::getStatus, ManagedFileStatus.ACTIVE.name())
                .isNull(FileAssetPO::getDeletedAt));
        return Optional.ofNullable(po).map(this::toDomain);
    }

    @Override
    public void markDeleted(ManagedFile file) {
        FileAssetPO update = new FileAssetPO();
        update.setId(file.id());
        update.setStatus(ManagedFileStatus.DELETED.name());
        update.setDeletedAt(Instant.now());
        files.update(update, new LambdaQueryWrapper<FileAssetPO>()
                .eq(FileAssetPO::getId, file.id())
                .eq(FileAssetPO::getTenantId, file.tenantId())
                .eq(FileAssetPO::getStatus, ManagedFileStatus.ACTIVE.name())
                .isNull(FileAssetPO::getDeletedAt));
    }

    private FileAssetPO toPo(ManagedFile file) {
        FileAssetPO po = new FileAssetPO();
        po.setId(file.id());
        po.setTenantId(file.tenantId());
        po.setName(file.name());
        po.setObjectKey(file.objectKey());
        po.setContentType(file.contentType());
        po.setSize(file.size());
        po.setUploadedBy(file.uploadedBy());
        po.setUploadedAt(file.uploadedAt());
        po.setStatus(file.status().name());
        return po;
    }

    private ManagedFile toDomain(FileAssetPO po) {
        return ManagedFile.restore(po.getId(), po.getTenantId(), po.getName(), po.getObjectKey(), po.getContentType(),
                po.getSize() == null ? 0 : po.getSize(), po.getUploadedBy(), po.getUploadedAt(),
                ManagedFileStatus.valueOf(po.getStatus()));
    }
}
