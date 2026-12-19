package com.ravel.system.application.apiroute.view;

public record ApiRouteView(long id, String routeCode, String sourceCode, String operationId, String method,
                           String path, String serviceName, String status, boolean authRequired, boolean aclEnabled,
                           long version, String syncStatus, int retryCount, String lastError, String lastSyncedAt) { }
