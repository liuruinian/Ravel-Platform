package com.ravel.system.application.apiroute.view;

public record OpenApiSourceView(String sourceCode, String displayName, String serviceName, String documentUrl,
                                String credentialSecretRef, boolean enabled, long version, String lastSyncStatus,
                                String lastSyncError, String lastSyncedAt, long activeRoutes) { }
