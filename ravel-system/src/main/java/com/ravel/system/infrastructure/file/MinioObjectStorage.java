package com.ravel.system.infrastructure.file;

import com.ravel.system.domain.file.ObjectStorage;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
public class MinioObjectStorage implements ObjectStorage {
    private final MinioClient client;
    private final MinioProperties properties;

    public MinioObjectStorage(MinioProperties properties) {
        this.properties = properties;
        this.client = MinioClient.builder().endpoint(properties.getEndpoint())
                .credentials(properties.getAccessKey(), properties.getSecretKey())
                .region(properties.getRegion()).build();
    }

    @Override
    public void put(String objectKey, String contentType, long size, InputStream content) {
        try {
            ensureBucket();
            client.putObject(PutObjectArgs.builder().bucket(properties.getBucket()).object(objectKey)
                    .contentType(contentType == null ? "application/octet-stream" : contentType)
                    .stream(content, size, -1).build());
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to upload object to MinIO", exception);
        }
    }

    @Override
    public void remove(String objectKey) {
        try {
            client.removeObject(RemoveObjectArgs.builder().bucket(properties.getBucket()).object(objectKey).build());
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to remove object from MinIO", exception);
        }
    }

    private void ensureBucket() throws Exception {
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(properties.getBucket()).build())) {
            client.makeBucket(MakeBucketArgs.builder().bucket(properties.getBucket()).region(properties.getRegion()).build());
        }
    }
}
