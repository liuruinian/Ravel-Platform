package com.ravel.system.application.apikey.command;

public record RetryApiKeyGatewaySyncCommand(java.util.UUID failureId, String operator) { }
