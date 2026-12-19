package com.ravel.system.application.apikey;

import com.ravel.system.application.apikey.command.ReplayApiKeyGatewayDeadLetterCommand;
import com.ravel.system.application.apikey.command.RetryApiKeyGatewaySyncCommand;
import com.ravel.system.domain.apikey.port.GatewayDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GatewaySyncApplicationService {
    private final GatewayDeliveryRepository deliveries;

    public GatewaySyncApplicationService(GatewayDeliveryRepository deliveries) { this.deliveries = deliveries; }

    public void retry(RetryApiKeyGatewaySyncCommand command) {
        deliveries.save(deliveries.lock(command.failureId()).retry(command.operator()));
    }

    public void replay(ReplayApiKeyGatewayDeadLetterCommand command) {
        deliveries.save(deliveries.lock(command.failureId()).replay(command.operator()));
    }
}
