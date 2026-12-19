package com.ravel.system.infrastructure.apiroute.persistence;

import com.ravel.system.application.apikey.query.PageResult;
import com.ravel.system.application.apiroute.query.*;
import com.ravel.system.application.apiroute.view.*;
import com.ravel.system.domain.apiroute.ApiRouteViolation;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ApiRouteQueryRepositoryImpl implements ApiRouteQueryRepository {
    private final JdbcTemplate sql;
    public ApiRouteQueryRepositoryImpl(JdbcTemplate sql) { this.sql = sql; }

    @Override public PageResult<ApiRouteView> list(ListApiRoutesQuery query) {
        String filter = """
                 FROM ravel_api_route_view WHERE (?='ALL' OR status=?) AND (?='' OR service_name=?)
                  AND position(lower(?) in lower(concat_ws(' ',service_name,operation_id,uri_pattern,http_method,route_code)))>0
                """;
        long count = sql.queryForObject("SELECT count(*) " + filter, Long.class, query.status(), query.status(),
                query.serviceName(), query.serviceName(), query.keyword().strip());
        var rows = sql.query("SELECT * " + filter + " ORDER BY service_name,uri_pattern,http_method,id LIMIT ? OFFSET ?",
                this::map, query.status(), query.status(), query.serviceName(), query.serviceName(), query.keyword().strip(),
                query.size(), (long) (query.page()-1)*query.size());
        return new PageResult<>(rows, count, query.page(), query.size());
    }

    private ApiRouteView map(ResultSet r, int index) throws SQLException {
        return new ApiRouteView(r.getLong("id"),r.getString("route_code"),r.getString("openapi_source_code"),
                r.getString("operation_id"),r.getString("http_method"),r.getString("uri_pattern"),
                r.getString("service_name"),r.getString("status"),r.getBoolean("auth_required"),r.getBoolean("acl_enabled"),
                r.getLong("route_version"),r.getString("sync_status"),r.getInt("retry_count"),r.getString("last_error"),
                r.getString("last_synced_at"));
    }

    @Override public List<OpenApiSourceView> sources(ListOpenApiSourcesQuery query) {
        return sql.query("""
                SELECT s.*,(SELECT count(*) FROM ravel_api_route_catalog r WHERE r.openapi_source_code=s.source_code
                        AND r.status='ACTIVE' AND r.del_flag='0') AS active_routes
                  FROM ravel_openapi_source s WHERE s.deleted_at IS NULL AND (NOT ? OR s.enabled)
                 ORDER BY s.source_code
                """, (r,i) -> new OpenApiSourceView(r.getString("source_code"), r.getString("display_name"),
                r.getString("service_name"),r.getString("document_url"),r.getString("credential_secret_ref"),
                r.getBoolean("enabled"), r.getLong("revision"), r.getString("last_sync_status"),
                r.getString("last_sync_error"),r.getString("last_synced_at"),r.getLong("active_routes")), query.enabledOnly());
    }

    @Override public ApiRouteSyncStatusView status(GetApiRouteSyncStatusQuery query) {
        var route = sql.query("SELECT * FROM ravel_api_route_view WHERE id=?", this::map, query.routeId())
                .stream().findFirst().orElseThrow(ApiRouteViolation::missing);
        var targets = sql.query("""
                SELECT a.target_code,a.status,a.attempt_count,a.last_error,a.updated_at
                  FROM ravel_gateway_sync_state s JOIN ravel_api_gateway_sync_attempt a ON a.outbox_event_id=s.event_id
                 WHERE s.aggregate_type='ApiRoute' AND s.aggregate_id=? ORDER BY a.target_code
                """, (r,i) -> new GatewayTargetView(r.getString("target_code"), r.getString("status"),
                r.getInt("attempt_count"),r.getString("last_error"),r.getString("updated_at")), Long.toString(query.routeId()));
        return new ApiRouteSyncStatusView(route, targets);
    }
}
