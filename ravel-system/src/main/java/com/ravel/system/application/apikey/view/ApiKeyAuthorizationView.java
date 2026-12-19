package com.ravel.system.application.apikey.view;

import java.util.List;

public record ApiKeyAuthorizationView(long apiKeyId, String tenantId, List<Long> routeIds, long version, long quota) { }
