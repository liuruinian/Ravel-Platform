package com.ravel.system.application.apikey.command;

public record ReplayApiKeyGatewayDeadLetterCommand(java.util.UUID failureId, String operator) { }
