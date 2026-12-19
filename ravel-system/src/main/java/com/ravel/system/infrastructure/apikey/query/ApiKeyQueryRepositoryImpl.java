package com.ravel.system.infrastructure.apikey.query;

import com.ravel.apisix.config.ApisixTargets;
import com.ravel.system.application.apikey.ApiKeyScope;
import com.ravel.system.application.apikey.port.ApiKeyRouteQuotaPolicy;
import com.ravel.system.application.apikey.query.*;
import com.ravel.system.application.apikey.view.*;
import com.ravel.system.domain.apikey.model.ApiKeyAccess;
import com.ravel.system.domain.apikey.model.ApiKeyViolation;
import com.ravel.system.infrastructure.apikey.persistence.ApiKeyRouteGrantMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;

@Repository
public class ApiKeyQueryRepositoryImpl implements ApiKeyQueryRepository, ApiKeyAuthorizationQueryRepository {
    private static final String SCOPE = """
              FROM ravel_api_key_state k LEFT JOIN ravel_gateway_sync_state s
                ON s.aggregate_type='ApiKey' AND s.aggregate_id=k.id::text AND s.tenant_id=k.tenant_id
             WHERE k.tenant_id=? AND k.del_flag='0'
            """;
    private static final String BASE = "SELECT k.*,s.sync_status,s.retry_count,s.last_error " + SCOPE;
    private static final String FILTER = """
             AND (?='ALL' OR CASE k.status WHEN 1 THEN 'ENABLED' ELSE 'DISABLED' END=?)
             AND position(lower(?) in lower(concat_ws(' ', k.customer_code, k.customer_name, k.app_key, k.username))) > 0
            """;
    private final ApisixTargets targets;
    private final JdbcTemplate sql;
    private final ApiKeyRouteGrantMapper grants;
    private final ApiKeyRouteQuotaPolicy quota;

    public ApiKeyQueryRepositoryImpl(JdbcTemplate sql, ApiKeyRouteGrantMapper grants, ApiKeyRouteQuotaPolicy quota, ApisixTargets targets) {
        this.targets = targets;
        this.sql = sql;
        this.grants = grants;
        this.quota = quota;
    }

    @Override public ApiKeySummaryView summary(GetApiKeySummaryQuery query) {
        return sql.queryForObject("""
                SELECT count(*), count(*) FILTER (WHERE k.bind_status=1),
                       count(*) FILTER (WHERE coalesce(s.sync_status,'PENDING') IN ('PENDING','RUNNING')),
                       count(*) FILTER (WHERE s.sync_status IN ('FAILED','DEAD'))
                """ + SCOPE, (row,i) -> new ApiKeySummaryView(row.getLong(1),row.getLong(2),row.getLong(3),
                row.getLong(4),!targets.clients().isEmpty()), ApiKeyScope.require(query.tenantId()));
    }

    @Override @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResult<ApiKeyView> page(ListApiKeysQuery query) {
        String tenant = ApiKeyScope.require(query.tenantId());
        String status = query.status();
        String keyword = query.keyword().strip();
        String group = switch (query.group()) {
            case "BOUND" -> " AND k.bind_status=1";
            case "PENDING" -> " AND coalesce(s.sync_status,'PENDING') IN ('PENDING','RUNNING')";
            case "FAILED" -> " AND s.sync_status IN ('FAILED','DEAD')";
            case "ALL" -> "";
            default -> throw new ApiKeyViolation("API_KEY_GROUP_INVALID","Unknown API-Key filter");
        };
        long total = sql.queryForObject("SELECT count(*) " + SCOPE + FILTER + group, Long.class,
                tenant, status, status, keyword);
        var items = sql.query(BASE + FILTER + group + " ORDER BY k.id DESC LIMIT ? OFFSET ?", this::map,
                tenant, status, status, keyword, query.size(), (long) (query.page() - 1) * query.size());
        return new PageResult<>(items, total, query.page(), query.size());
    }

    @Override public ApiKeyView find(GetApiKeyDetailQuery query) {
        return sql.query(BASE + " AND k.id=?", this::map, ApiKeyScope.require(query.tenantId()), query.apiKeyId())
                .stream().findFirst().orElseThrow(ApiKeyViolation::missing);
    }

    @Override @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiKeyAuthorizationView selection(ListApiKeyAuthorizedRoutesQuery query) {
        var key = find(new GetApiKeyDetailQuery(query.tenantId(), query.apiKeyId()));
        return new ApiKeyAuthorizationView(key.id(), key.tenantId(), grants.activeRouteIds(key.tenantId(), key.id()),
                key.grantVersion(), quota.limitFor(key.tenantId()));
    }

    private ApiKeyView map(ResultSet row, int index) throws SQLException {
        boolean enabled = row.getInt("status") == 1;
        long count = row.getLong("route_count");
        String sync = row.getString("sync_status");
        var access = new ApiKeyAccess(row.getBoolean("tenant_active"), row.getBoolean("subscription_active"),
                row.getBoolean("user_active"));
        return new ApiKeyView(row.getLong("id"), row.getString("tenant_id"), row.getString("customer_code"),
                row.getString("customer_name"), row.getString("customer_type"), row.getString("contact_person"),
                row.getString("contact_phone"), row.getString("contact_email"), row.getString("region"),
                row.getString("remark"), row.getString("app_key"), row.getObject("user_id", Long.class),
                row.getString("username"), enabled ? "ENABLED" : "DISABLED", true, row.getLong("version"),
                row.getLong("grant_version"), count, sync == null ? "PENDING" : sync,
                access.reason(false, enabled, row.getInt("bind_status") == 1, count),
                row.getInt("retry_count"), row.getString("last_error"), "DEAD".equals(sync),
                row.getString("bind_time"), row.getString("unbind_time"), row.getString("bind_by"));
    }
}
