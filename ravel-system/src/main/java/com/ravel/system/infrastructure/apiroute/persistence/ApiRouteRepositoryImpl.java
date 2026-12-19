package com.ravel.system.infrastructure.apiroute.persistence;

import com.ravel.system.domain.apiroute.*;
import com.ravel.system.domain.apiroute.port.ApiRouteRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.util.List;

@Repository
public class ApiRouteRepositoryImpl implements ApiRouteRepository {
    private static final String CATALOG = "SELECT * FROM ravel_api_route_catalog WHERE del_flag='0' ";
    private final JdbcTemplate sql;
    private final ApiRouteOutbox events;
    private final Clock clock;

    public ApiRouteRepositoryImpl(JdbcTemplate sql, ApiRouteOutbox events, Clock clock) {
        this.sql = sql;
        this.events = events;
        this.clock = clock;
    }

    @Override public List<ApiRoute> catalog(String sourceCode, boolean lock) {
        return sql.query(CATALOG + "AND openapi_source_code=? ORDER BY id" + (lock ? " FOR UPDATE" : ""), this::map, sourceCode);
    }

    @Override public ApiRoute lock(long id) {
        return sql.query(CATALOG + "AND id=? FOR UPDATE", this::map, id).stream().findFirst()
                .orElseThrow(ApiRouteViolation::missing);
    }

    @Override public long activeCount(String code) {
        return sql.queryForObject("""
                SELECT count(*) FROM ravel_api_route_catalog WHERE openapi_source_code=? AND status='ACTIVE' AND del_flag='0'
                """, Long.class, code);
    }

    private ApiRoute map(ResultSet row, int index) throws SQLException {
        var operation = OpenApiOperation.of(row.getString("openapi_source_code"),row.getString("operation_id"),
                row.getString("http_method"), row.getString("uri_pattern"), row.getString("service_name"),
                row.getString("upstream_url"));
        if (!operation.routeCode().equals(row.getString("route_code"))) throw ApiRouteViolation.conflict();
        return ApiRoute.restore(row.getLong("id"), operation, row.getString("status"), row.getLong("route_version"),
                row.getLong("acl_revision"));
    }

    @Override @Transactional(propagation = Propagation.MANDATORY)
    public long save(ApiRoute.Change change, String actor) {
        var route = change.route();
        var operation = route.operation();
        long id = route.id();
        try {
            if (id == 0) {
                id = sql.queryForObject("""
                        INSERT INTO ravel_api_route_catalog(route_code,openapi_source_code,operation_id,http_method,
                            uri_pattern,service_name,upstream_url,auth_required,acl_enabled,created_by,updated_by)
                        VALUES (?,?,?,?,?,?,?,?,?,?,?) RETURNING id
                        """, Long.class, operation.routeCode(), operation.sourceCode(), operation.operationId(),
                        operation.method(), operation.path(), operation.serviceName(), operation.upstream(),
                        route.authRequired(), route.aclEnabled(), actor, actor);
            } else if (sql.update("""
                        UPDATE ravel_api_route_catalog SET service_name=?,upstream_url=?,status=?,route_version=?,acl_revision=?,
                               last_sync_status='PENDING',last_sync_error=NULL,updated_at=now(),updated_by=?
                         WHERE id=? AND route_code=? AND route_version=? AND del_flag='0'
                        """, operation.serviceName(), operation.upstream(), route.status(), route.version(), route.aclRevision(), actor,
                    id, operation.routeCode(), route.version()-1) != 1) {
                throw ApiRouteViolation.conflict();
            }
        } catch (DuplicateKeyException duplicate) {
            throw new ApiRouteViolation("API_ROUTE_DUPLICATE", "Another route owns the same HTTP method and path");
        }
        events.append(change.event(id, clock.instant()), actor);
        return id;
    }
}
