package com.ravel.system.application.apikey.command;

public record DisableApiKeyCommand(String tenantId, long apiKeyId, long expectedVersion, String operator) { }
