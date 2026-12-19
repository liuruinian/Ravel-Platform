package com.ravel.system.application.apikey.command;

public record RotateApiKeySecretCommand(String tenantId, long apiKeyId, long expectedVersion, String operator) { }
