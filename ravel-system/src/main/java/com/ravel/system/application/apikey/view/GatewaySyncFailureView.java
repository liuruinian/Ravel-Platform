package com.ravel.system.application.apikey.view;

public record GatewaySyncFailureView(java.util.UUID id, String tenantId, String targetCode, String resourceType,
                                     String resourceId, long desiredVersion, String status, int attemptCount,
                                     String lastError, String nextRetryAt, String updatedAt) { }
