package com.ravel.system.application.apikey.command;

public record DeleteApiKeyCommand(String tenantId, long apiKeyId, long expectedVersion, String operator) { }
