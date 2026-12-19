package com.ravel.system.application.apikey.command;

public record UpdateApiKeyProfileCommand(String tenantId, long apiKeyId, ApiKeyProfile profile, long expectedVersion, String operator) { }
