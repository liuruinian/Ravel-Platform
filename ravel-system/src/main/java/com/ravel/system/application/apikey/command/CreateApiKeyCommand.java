package com.ravel.system.application.apikey.command;

public record CreateApiKeyCommand(String tenantId, ApiKeyProfile profile, String appKey, String operator) {
    public CreateApiKeyCommand(String tenantId, String code, String name, String appKey, String operator) {
        this(tenantId, new ApiKeyProfile(code, name, "", "", "", "", "", ""), appKey, operator);
    }
}
