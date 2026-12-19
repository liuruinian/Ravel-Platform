package com.ravel.system.application.apikey.command;

public record UnbindApiKeyUserCommand(String tenantId, long apiKeyId, long expectedVersion, String operator) { }
