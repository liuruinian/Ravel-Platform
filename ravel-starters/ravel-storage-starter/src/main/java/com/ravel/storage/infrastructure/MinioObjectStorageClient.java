package com.ravel.storage.infrastructure;

import com.ravel.storage.config.StorageProperties;
import com.ravel.storage.port.ObjectStorageClient;
import io.minio.*;
import io.minio.http.Method;

import java.io.InputStream;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

public class MinioObjectStorageClient implements ObjectStorageClient {
    private final MinioClient client;
    private final StorageProperties properties;

    public MinioObjectStorageClient(StorageProperties properties) {
        this.properties = properties;
        this.client = MinioClient.builder().endpoint(properties.getEndpoint()).credentials(properties.getAccessKey(), properties.getSecretKey()).region(properties.getRegion()).build();
    }

    @Override
    public void put(String objectKey, String contentType, long size, InputStream content) {
        try {
            ensureBucket();
            client.putObject(PutObjectArgs.builder().bucket(properties.getBucket()).object(objectKey).contentType(contentType).stream(content, size, -1).build());
        } catch (Exception exception) { throw new IllegalStateException("Unable to upload object to MinIO", exception); }
    }

    @Override
    public void delete(String objectKey) {
        try { client.removeObject(RemoveObjectArgs.builder().bucket(properties.getBucket()).object(objectKey).build()); }
        catch (Exception exception) { throw new IllegalStateException("Unable to delete object from MinIO", exception); }
    }

    @Override
    public String presignGet(String objectKey, Duration expiry) {
        try {
            int seconds = (int) Math.min(TimeUnit.DAYS.toSeconds(7), Math.max(1, expiry.toSeconds()));
            return client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder().method(Method.GET).bucket(properties.getBucket()).object(objectKey).expiry(seconds).build());
        } catch (Exception exception) { throw new IllegalStateException("Unable to create download URL", exception); }
    }

    private void ensureBucket() throws Exception {
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(properties.getBucket()).build())) {
            client.makeBucket(MakeBucketArgs.builder().bucket(properties.getBucket()).region(properties.getRegion()).build());
        }
    }
}
