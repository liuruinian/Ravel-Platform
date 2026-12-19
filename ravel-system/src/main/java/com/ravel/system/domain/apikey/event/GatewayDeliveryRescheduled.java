package com.ravel.system.domain.apikey.event;

public record GatewayDeliveryRescheduled(java.util.UUID attemptId, String eventId, String tenantId,
                                         String targetCode, String previousStatus, String operator) { }
