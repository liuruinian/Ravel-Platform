package com.ravel.apisix.port;

import com.ravel.apisix.model.ApisixConsumer;

public interface ApisixConsumerPort {
    void upsertConsumer(ApisixConsumer consumer);
    void deleteConsumer(String username, String tenantId);
}
