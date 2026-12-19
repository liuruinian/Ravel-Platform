package com.ravel.system.application.file;

import com.ravel.storage.application.StorageDownloadUrlView;
import com.ravel.storage.application.StorageFileService;
import com.ravel.storage.application.StorageFileView;
import com.ravel.storage.application.StorageUploadCommand;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * System-service adapter for the reusable storage starter. Business rules stay
 * in the starter application and domain layers.
 */
@Service
public class FileAssetApplicationService {
    private final StorageFileService storageFiles;

    public FileAssetApplicationService(StorageFileService storageFiles) {
        this.storageFiles = storageFiles;
    }

    public FileAssetView upload(UploadFileCommand command) {
        StorageFileView view = storageFiles.upload(new StorageUploadCommand(
                command.fileName(), command.contentType(), command.size(), command.uploadedBy(), command.content()));
        return toView(view);
    }

    public List<FileAssetView> list(ListFileAssetsQuery query) {
        return storageFiles.list().stream().map(this::toView).toList();
    }

    public void delete(String id) {
        storageFiles.delete(id);
    }

    public StorageDownloadUrlView downloadUrl(String id) {
        return storageFiles.downloadUrl(id);
    }

    private FileAssetView toView(StorageFileView view) {
        return new FileAssetView(view.id(), view.name(), view.objectKey(), view.contentType(), view.size(),
                view.uploadedAt(), view.uploadedBy(), view.status());
    }
}
