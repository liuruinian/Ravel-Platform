package com.ravel.system.application.file;

import java.time.Instant;

public record FileAssetView(String id, String name, String objectKey, String contentType, long size,
                            Instant uploadedAt, String uploadedBy, String status) { }
