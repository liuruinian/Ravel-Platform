package com.ravel.system.domain.apikey.event;

public record ApiKeyGatewaySyncDeadLettered(String eventId, String resourceId, String targetCode, String errorCode) { }
