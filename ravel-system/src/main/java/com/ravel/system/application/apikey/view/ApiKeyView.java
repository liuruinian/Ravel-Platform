package com.ravel.system.application.apikey.view;

/** Explicit whitelist. Neither the encrypted value nor the secret is selected. */
public record ApiKeyView(long id, String tenantId, String customerCode, String customerName, String customerType,
                         String contactPerson, String contactPhone, String contactEmail, String region, String remark,
                         String appKey, Long userId, String username, String status, boolean secretConfigured,
                         long version, long grantVersion, long authorizedRouteCount, String syncStatus,
                         String effectiveAccessReason, int retryCount, String lastError, boolean deadLetter,
                         String bindTime, String unbindTime, String bindBy) { }
