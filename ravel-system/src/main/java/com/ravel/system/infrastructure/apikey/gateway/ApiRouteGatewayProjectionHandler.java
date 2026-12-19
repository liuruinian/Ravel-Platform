package com.ravel.system.infrastructure.apikey.gateway;

import com.ravel.apisix.model.ApisixRoute;
import com.ravel.system.application.event.DeliveryFailure;
import com.ravel.system.application.event.OutboxMessage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.net.URI;

@Component
public class ApiRouteGatewayProjectionHandler {
    private final JdbcTemplate sql;

    public ApiRouteGatewayProjectionHandler(JdbcTemplate sql) {
        this.sql = sql;
    }

    GatewayChange load(OutboxMessage event) {
        if (event.tenantId() != null) throw new DeliveryFailure("API_ROUTE_INVALID_SCOPE", false);
        return sql.query("""
                SELECT route_code,route_version,http_method,uri_pattern,upstream_url,status,del_flag
                FROM ravel_api_route_catalog WHERE id=?
                """, (rs, index) -> {
            String code = rs.getString("route_code");
            long version = rs.getLong("route_version");
            if (!"ACTIVE".equals(rs.getString("status")) || !"0".equals(rs.getString("del_flag"))) {
                return new GatewayChange(version, client -> client.deleteRoute(code));
            }
            String method = rs.getString("http_method");
            String path = rs.getString("uri_pattern");
            String server = rs.getString("upstream_url");
            return new GatewayChange(version, client -> client.upsertRoute(
                    ApisixRoute.secured(code, method, path, URI.create(server))));
        }, Long.parseLong(event.aggregateId())).stream().findFirst()
                .orElseThrow(() -> new DeliveryFailure("API_ROUTE_MISSING", false));
    }
}
