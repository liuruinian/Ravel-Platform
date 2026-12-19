package com.ravel.system.application.apikey.query;

public record ListApiKeysQuery(String tenantId, String keyword, String status, int page, int size) {
    public ListApiKeysQuery(String tenantId) { this(tenantId, "", "ALL", 1, 50); }
}
