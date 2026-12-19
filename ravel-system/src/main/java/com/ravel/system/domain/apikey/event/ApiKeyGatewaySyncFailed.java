package com.ravel.system.domain.apikey.event;

public record ApiKeyGatewaySyncFailed(String eventId, String resourceId, String targetCode, String errorCode) { }
