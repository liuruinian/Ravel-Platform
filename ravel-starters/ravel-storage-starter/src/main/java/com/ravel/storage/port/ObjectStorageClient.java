package com.ravel.storage.port;

import java.io.InputStream;
import java.time.Duration;

public interface ObjectStorageClient {
    void put(String objectKey, String contentType, long size, InputStream content);
    void delete(String objectKey);
    String presignGet(String objectKey, Duration expiry);
}
