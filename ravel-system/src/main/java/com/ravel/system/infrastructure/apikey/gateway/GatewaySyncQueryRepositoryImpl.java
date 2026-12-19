package com.ravel.system.infrastructure.apikey.gateway;

import com.ravel.system.application.apikey.query.*;
import com.ravel.system.application.apikey.view.GatewaySyncFailureView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.UUID;

@Repository
public class GatewaySyncQueryRepositoryImpl implements GatewaySyncQueryRepository {
    private static final String FILTER = """
             FROM ravel_api_gateway_sync_attempt a JOIN ravel_outbox_event e ON a.outbox_event_id=e.id
            WHERE a.status IN ('FAILED','DEAD') AND e.status=a.status
            """;
    private final JdbcTemplate sql;
    public GatewaySyncQueryRepositoryImpl(JdbcTemplate sql) { this.sql = sql; }

    @Override public PageResult<GatewaySyncFailureView> listFailures(ListApiGatewaySyncFailuresQuery query) {
        long total = sql.queryForObject("SELECT count(*) " + FILTER, Long.class);
        var items = sql.query("SELECT a.*, e.tenant_id,e.next_retry_at AS retry_at " + FILTER
                + " ORDER BY a.updated_at DESC,a.id LIMIT ? OFFSET ?", (r, i) -> new GatewaySyncFailureView(
                r.getObject("id", UUID.class), r.getString("tenant_id"), r.getString("target_code"),
                r.getString("resource_type"), r.getString("resource_id"), r.getLong("desired_version"),
                r.getString("status"), r.getInt("attempt_count"), r.getString("last_error"),
                r.getString("retry_at"), r.getString("updated_at")), query.size(), (long)(query.page()-1)*query.size());
        return new PageResult<>(items, total, query.page(), query.size());
    }
}
