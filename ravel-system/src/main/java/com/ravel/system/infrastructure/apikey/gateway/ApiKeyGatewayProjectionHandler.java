package com.ravel.system.infrastructure.apikey.gateway;

import com.ravel.apisix.model.ApisixConsumer;
import com.ravel.system.application.apikey.ApiKeyScope;
import com.ravel.system.application.event.DeliveryFailure;
import com.ravel.system.application.event.OutboxMessage;
import com.ravel.system.domain.apikey.model.ApiKeyAccess;
import com.ravel.system.domain.apikey.model.EncryptedApiSecret;
import com.ravel.system.domain.apikey.port.ApiKeySecretProtector;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.List;

/** Resolve the latest key, subscription, user, tenant and authorization in one PostgreSQL snapshot. */
@Component
public class ApiKeyGatewayProjectionHandler {
    private final JdbcTemplate sql;
    private final ApiKeySecretProtector secrets;

    public ApiKeyGatewayProjectionHandler(JdbcTemplate sql, ApiKeySecretProtector secrets) {
        this.sql = sql;
        this.secrets = secrets;
    }

    GatewayChange load(OutboxMessage event) {
        String tenant = ApiKeyScope.require(event.tenantId());
        var row = sql.query("""
                SELECT s.*, k.secret_key, ARRAY(
                    SELECT r.acl_label FROM ravel_api_key_route_grant g
                    JOIN ravel_api_route_projection r ON r.id=g.route_id
                    WHERE g.api_key_id=k.id AND g.tenant_id=k.tenant_id AND g.status='ACTIVE' AND g.del_flag='0'
                      AND r.status='ACTIVE' AND r.del_flag='0' ORDER BY r.route_code) AS codes
                  FROM ravel_api_key_state s JOIN apisix_ak_custom_binds k ON s.id=k.id AND s.tenant_id=k.tenant_id
                 WHERE s.tenant_id=? AND s.id=?
                """, (rs, index) -> new State(rs.getString("tenant_id"), rs.getString("app_key"), rs.getString("secret_key"),
                "1".equals(rs.getString("del_flag")), rs.getInt("status")==1, rs.getInt("bind_status")==1,
                new ApiKeyAccess(rs.getBoolean("tenant_active"), rs.getBoolean("subscription_active"), rs.getBoolean("user_active")),
                rs.getLong("version"), rs.getLong("grant_version"), List.of((String[]) rs.getArray("codes").getArray())),
                tenant, Long.parseLong(event.aggregateId()));
        return project(row.stream().findFirst().orElseThrow(() -> new DeliveryFailure("API_KEY_SCOPE_MISSING", false)));
    }

    GatewayChange project(State state) {
        ApiKeyScope.require(state.tenant());
        long version = Math.max(state.keyVersion(), state.grantVersion());
        if (!state.access().allowsConsumer(state.deleted(), state.enabled(), state.bound())) {
            return new GatewayChange(version, client -> client.deleteConsumer(state.appKey(), state.tenant()));
        }
        return new GatewayChange(version, client -> {
            String plain;
            try {
                plain = secrets.decrypt(EncryptedApiSecret.of(state.encrypted()));
            } catch (RuntimeException unavailable) {
                throw new DeliveryFailure("API_KEY_KEK_UNAVAILABLE", false);
            }
            client.upsertConsumer(ApisixConsumer.hmac(state.appKey(), state.tenant(), plain, state.routes()));
        });
    }

    record State(String tenant, String appKey, String encrypted, boolean deleted, boolean enabled, boolean bound,
                 ApiKeyAccess access, long keyVersion, long grantVersion, List<String> routes) {
        @Override public String toString() { return "State[REDACTED]"; }
    }
}
