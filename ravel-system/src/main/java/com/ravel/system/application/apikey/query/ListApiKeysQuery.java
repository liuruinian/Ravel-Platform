package com.ravel.system.application.apikey.query;

public record ListApiKeysQuery(String tenantId, String keyword, String status, String group, int page, int size) {
    public ListApiKeysQuery(String tenantId) { this(tenantId, "", "ALL", "ALL", 1, 50); }
}
