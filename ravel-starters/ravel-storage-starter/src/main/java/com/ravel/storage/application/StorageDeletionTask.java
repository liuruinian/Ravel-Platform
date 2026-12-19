package com.ravel.storage.application;

import java.time.Instant;

public record StorageDeletionTask(String id, String tenantId, String fileId, String objectKey,
                                  int attemptCount, Instant createdAt) { }
