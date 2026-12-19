package com.ravel.system.domain.apikey.port;

import com.ravel.system.domain.apikey.event.GatewayDeliveryRescheduled;
import com.ravel.system.domain.apikey.model.GatewayDelivery;
import java.util.UUID;

public interface GatewayDeliveryRepository {
    GatewayDelivery lock(UUID attempt);
    void save(GatewayDeliveryRescheduled change);
}
