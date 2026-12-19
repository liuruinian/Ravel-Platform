package com.ravel.system.infrastructure.apikey.gateway;

import com.ravel.apisix.client.ApisixRemoteException;
import com.ravel.apisix.config.ApisixTargets;
import com.ravel.system.application.event.DeliveryFailure;
import com.ravel.system.application.event.OutboxMessage;
import com.ravel.system.application.event.port.OutboxProjection;
import org.springframework.stereotype.Component;
import java.util.Set;

@Component
public class GatewayProjectionDispatcher implements OutboxProjection {
    private final ApisixTargets targets;
    private final ApiKeyGatewayProjectionHandler keys;
    private final ApiRouteGatewayProjectionHandler routes;
    private final GatewaySyncAttempts attempts;

    public GatewayProjectionDispatcher(ApisixTargets targets, ApiKeyGatewayProjectionHandler keys,
                                       ApiRouteGatewayProjectionHandler routes, GatewaySyncAttempts attempts) {
        this.targets = targets;
        this.keys = keys;
        this.routes = routes;
        this.attempts = attempts;
    }

    @Override public Set<String> aggregateTypes() { return Set.of("ApiKey", "ApiRoute"); }
    @Override public boolean enabled() { return !targets.clients().isEmpty(); }

    @Override public void reconcile(OutboxMessage event) {
        if (!enabled()) throw new DeliveryFailure("APISIX_NOT_CONFIGURED", true);
        GatewayChange change;
        try {
            change = "ApiKey".equals(event.aggregateType()) ? keys.load(event) : routes.load(event);
        } catch (DeliveryFailure failure) {
            change = new GatewayChange(attempts.recordedVersion(event), client -> { throw failure; });
        } catch (RuntimeException readFailure) {
            // Record failures even before an HTTP call. Raw database errors can contain sensitive data.
            change = new GatewayChange(attempts.recordedVersion(event), client -> {
                throw new DeliveryFailure("APISIX_PROJECTION_FAILED", true);
            });
        }
        for (String missing : attempts.missingTargets(event)) {
            if (attempts.begin(event, missing, change.version())) {
                attempts.finish(event, missing, "APISIX_TARGET_UNAVAILABLE", false);
            }
        }
        for (var client : targets.clients()) {
            String target = client.targetCode();
            if (!attempts.begin(event, target, change.version())) continue;
            String error = null;
            boolean retryable = true;
            try {
                change.send().accept(client);
            } catch (ApisixRemoteException remote) {
                error = new DeliveryFailure(remote.getMessage(), remote.retryable()).getMessage();
                retryable = remote.retryable();
            } catch (DeliveryFailure classified) {
                error = classified.getMessage();
                retryable = classified.retryable();
            } catch (RuntimeException unexpected) {
                error = "APISIX_DELIVERY_FAILED";
            }
            attempts.finish(event, target, error, retryable);
        }
        attempts.verifyCompletion(event);
    }
}
