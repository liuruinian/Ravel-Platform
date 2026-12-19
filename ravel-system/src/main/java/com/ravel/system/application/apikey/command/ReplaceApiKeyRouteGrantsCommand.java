package com.ravel.system.application.apikey.command;

import java.util.List;

public record ReplaceApiKeyRouteGrantsCommand(String tenantId, long apiKeyId,
                                              List<Long> routeIds, long expectedVersion,
                                              String operator) { }
