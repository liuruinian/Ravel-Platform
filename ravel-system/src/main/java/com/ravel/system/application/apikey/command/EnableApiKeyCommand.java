package com.ravel.system.application.apikey.command;

public record EnableApiKeyCommand(String tenantId, long apiKeyId, long expectedVersion, String operator) { }
