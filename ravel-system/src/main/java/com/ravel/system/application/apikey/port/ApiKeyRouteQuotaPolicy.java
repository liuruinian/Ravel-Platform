package com.ravel.system.application.apikey.port;

public interface ApiKeyRouteQuotaPolicy {
    long limitFor(String tenantId);
}
