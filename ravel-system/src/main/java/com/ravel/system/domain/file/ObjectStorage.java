package com.ravel.system.domain.file;

import java.io.InputStream;

/** Domain port for object storage. MinIO and other SDKs stay in Infrastructure. */
public interface ObjectStorage {
    void put(String objectKey, String contentType, long size, InputStream content);
    void remove(String objectKey);
}
