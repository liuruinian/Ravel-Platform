package com.ravel.system.application.file;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ravel.security.context.TenantContext;
import com.ravel.system.domain.file.FileAsset;
import com.ravel.system.domain.file.FileAssetStatus;
import com.ravel.system.domain.file.ObjectStorage;
import com.ravel.system.infrastructure.file.FileAssetMapper;
import com.ravel.system.infrastructure.file.FileAssetPO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class FileAssetApplicationService {
    private final FileAssetMapper files;
    private final ObjectStorage storage;
    public FileAssetApplicationService(FileAssetMapper files, ObjectStorage storage) { this.files = files; this.storage = storage; }

    @Transactional
    public FileAssetView upload(UploadFileCommand command) {
        String tenantId = TenantContext.requireTenantId();
        String id = UUID.randomUUID().toString();
        String objectKey = tenantId + "/" + id + "/" + command.fileName();
        FileAsset asset = FileAsset.uploaded(id, tenantId, command.fileName(), objectKey, command.contentType(), command.size(), command.uploadedBy(), Instant.now());
        storage.put(objectKey, command.contentType(), command.size(), command.content());
        files.insert(toPO(asset));
        return FileAssetView.from(asset);
    }

    public List<FileAssetView> list(ListFileAssetsQuery query) {
        String tenantId = TenantContext.requireTenantId();
        if (query.tenantId() != null && !tenantId.equals(query.tenantId())) throw new SecurityException("Tenant mismatch");
        return files.findActiveByTenant(tenantId).stream().map(this::toDomain).map(FileAssetView::from).toList();
    }

    @Transactional
    public void delete(String id) {
        String tenantId = TenantContext.requireTenantId();
        FileAssetPO po = files.selectOne(new LambdaQueryWrapper<FileAssetPO>().eq(FileAssetPO::getId, id).eq(FileAssetPO::getTenantId, tenantId).isNull(FileAssetPO::getDeletedAt));
        if (po == null) throw new IllegalArgumentException("File asset not found");
        FileAsset asset = toDomain(po); asset.delete();
        po.setStatus(FileAssetStatus.DELETED.name()); po.setDeletedAt(Instant.now()); files.updateById(po);
        storage.remove(asset.objectKey());
    }

    private FileAssetPO toPO(FileAsset asset) { FileAssetPO po = new FileAssetPO(); po.setId(asset.id()); po.setTenantId(asset.tenantId()); po.setName(asset.name()); po.setObjectKey(asset.objectKey()); po.setContentType(asset.contentType()); po.setSize(asset.size()); po.setUploadedBy(asset.uploadedBy()); po.setUploadedAt(asset.uploadedAt()); po.setStatus(asset.status().name()); return po; }
    private FileAsset toDomain(FileAssetPO po) { return FileAsset.restore(po.getId(), po.getTenantId(), po.getName(), po.getObjectKey(), po.getContentType(), po.getSize() == null ? 0 : po.getSize(), po.getUploadedBy(), po.getUploadedAt(), FileAssetStatus.valueOf(po.getStatus())); }
}
