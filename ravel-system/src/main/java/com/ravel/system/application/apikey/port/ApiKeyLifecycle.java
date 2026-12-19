package com.ravel.system.application.apikey.port;

/** Schedule gateway access recalculation inside the identity or subscription transaction. */
public interface ApiKeyLifecycle {
    void userChanged(String tenantId, long userId);
    void tenantChanged(String tenantId, String reason);
}
