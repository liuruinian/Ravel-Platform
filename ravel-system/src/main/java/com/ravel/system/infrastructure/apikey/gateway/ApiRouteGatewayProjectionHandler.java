package com.ravel.system.infrastructure.apikey.gateway;

import com.ravel.apisix.model.ApisixRoute;
import com.ravel.system.infrastructure.apiroute.openapi.UpstreamAllowlistValidator;
import com.ravel.system.domain.apiroute.ApiRouteViolation;
import com.ravel.system.application.event.DeliveryFailure;
import com.ravel.system.application.event.OutboxMessage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.net.URI;

@Component
public class ApiRouteGatewayProjectionHandler {
    private final JdbcTemplate sql;

    private final UpstreamAllowlistValidator validator;

    public ApiRouteGatewayProjectionHandler(JdbcTemplate sql, UpstreamAllowlistValidator validator) {
        this.validator = validator;
        this.sql = sql;
    }

    GatewayChange load(OutboxMessage event) {
        if (event.tenantId() != null) throw new DeliveryFailure("API_ROUTE_INVALID_SCOPE", false);
        return sql.query("""
                SELECT route_code,acl_label,route_version,http_method,uri_pattern,upstream_url,status,del_flag
                FROM ravel_api_route_projection WHERE id=?
                """, (rs, index) -> {
            String code = rs.getString("route_code");
            long version = rs.getLong("route_version");
            if (!"ACTIVE".equals(rs.getString("status")) || !"0".equals(rs.getString("del_flag"))) {
                return new GatewayChange(version, client -> client.deleteRoute(code));
            }
            String aclLabel = rs.getString("acl_label");
            String method = rs.getString("http_method");
            String path = rs.getString("uri_pattern");
            String server = rs.getString("upstream_url");
            return new GatewayChange(version, client -> {
                try {
                    URI upstream = URI.create(server);
                    validator.upstream(upstream);
                    client.upsertRoute(ApisixRoute.secured(code, aclLabel, method, path, upstream));
                } catch (ApiRouteViolation denied) {
                    throw new DeliveryFailure(denied.code(), "OPENAPI_DNS_FAILED".equals(denied.code()));
                }
            });
        }, Long.parseLong(event.aggregateId())).stream().findFirst()
                .orElseThrow(() -> new DeliveryFailure("API_ROUTE_MISSING", false));
    }
}
