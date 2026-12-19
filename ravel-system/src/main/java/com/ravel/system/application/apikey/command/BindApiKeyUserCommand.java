package com.ravel.system.application.apikey.command;

public record BindApiKeyUserCommand(String tenantId, long apiKeyId, long userId, long expectedVersion, String operator) { }
