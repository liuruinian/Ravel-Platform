package com.ravel.system.domain.apikey.model;

import com.ravel.system.domain.apikey.event.GatewayDeliveryRescheduled;
import java.util.UUID;

/** A delivery belongs to its originating event. A retry cannot change its tenant, resource or target. */
public final class GatewayDelivery {
    private final UUID attemptId;
    private final String eventId;
    private final String tenantId;
    private final String target;
    private final String status;
    private final String eventStatus;

    private GatewayDelivery(UUID attemptId, String eventId, String tenantId, String target, String status, String eventStatus) {
        this.attemptId = attemptId;
        this.eventId = eventId;
        this.tenantId = tenantId;
        this.target = target;
        this.status = status;
        this.eventStatus = eventStatus;
    }

    public static GatewayDelivery restore(UUID id, String eventId, String tenant, String target, String status, String eventStatus) {
        return new GatewayDelivery(id, eventId, tenant, target, status, eventStatus);
    }

    public GatewayDeliveryRescheduled retry(String actor) { return request("FAILED", actor); }
    public GatewayDeliveryRescheduled replay(String actor) { return request("DEAD", actor); }

    private GatewayDeliveryRescheduled request(String required, String actor) {
        if (!required.equals(status) || !required.equals(eventStatus)) {
            throw new ApiKeyViolation("GATEWAY_SYNC_CONFLICT", "Delivery state changed, refresh and retry");
        }
        return new GatewayDeliveryRescheduled(attemptId, eventId, tenantId, target, required, actor);
    }
}
