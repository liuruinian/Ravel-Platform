package com.ravel.system.application.file;

import com.ravel.system.domain.file.FileAsset;

import java.time.Instant;

public record FileAssetView(String id, String name, String objectKey, String contentType, long size,
                            Instant uploadedAt, String uploadedBy, String status) {
    public static FileAssetView from(FileAsset asset) {
        return new FileAssetView(asset.id(), asset.name(), asset.objectKey(), asset.contentType(), asset.size(),
                asset.uploadedAt(), asset.uploadedBy(), asset.status().name());
    }
}
