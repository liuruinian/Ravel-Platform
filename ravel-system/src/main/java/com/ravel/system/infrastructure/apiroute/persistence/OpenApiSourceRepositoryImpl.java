package com.ravel.system.infrastructure.apiroute.persistence;

import com.ravel.system.domain.apiroute.*;
import com.ravel.system.domain.apiroute.port.OpenApiSourceRepository;
import com.ravel.system.infrastructure.apikey.event.GatewayAudit;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class OpenApiSourceRepositoryImpl implements OpenApiSourceRepository {
    private static final String SOURCES = "SELECT * FROM ravel_openapi_source WHERE deleted_at IS NULL ";
    private final JdbcTemplate sql;
    private final GatewayAudit audit;

    public OpenApiSourceRepositoryImpl(JdbcTemplate sql, GatewayAudit audit) {
        this.sql = sql;
        this.audit = audit;
    }

    @Override public OpenApiSource find(String code, boolean lock) {
        return sql.query(SOURCES + "AND source_code=?" + (lock ? " FOR UPDATE" : ""), this::map, code)
                .stream().findFirst().orElseThrow(ApiRouteViolation::missing);
    }

    @Override public List<OpenApiSource> enabled(String code) {
        if (code != null) {
            var source = find(code, false);
            source.requireEnabled();
            return List.of(source);
        }
        return sql.query(SOURCES + "AND enabled ORDER BY source_code", this::map);
    }

    private OpenApiSource map(ResultSet r, int i) throws SQLException {
        var settings = new OpenApiSettings(r.getString("display_name"), r.getString("service_name"),
                r.getString("document_url"), r.getString("credential_secret_ref"), r.getBoolean("enabled"));
        if (!settings.address().getHost().equalsIgnoreCase(r.getString("allowed_host"))) throw ApiRouteViolation.forbiddenAddress();
        return OpenApiSource.restore(r.getString("source_code"), settings, r.getLong("revision"));
    }

    @Override @Transactional
    public void insert(OpenApiSource source, String actor) {
        var s = source.settings();
        try {
            sql.update("""
                    INSERT INTO ravel_openapi_source(source_code,display_name,document_url,service_name,allowed_host,
                        enabled,credential_secret_ref,created_by,updated_by) VALUES (?,?,?,?,?,?,?,?,?)
                    """, source.code(), s.displayName(), s.documentUrl(), s.serviceName(), s.address().getHost(),
                    s.enabled(), s.credentialSecretRef(), actor, actor);
        } catch (DuplicateKeyException duplicate) {
            throw new ApiRouteViolation("OPENAPI_SOURCE_DUPLICATE", "Source code is already reserved");
        }
        audit.append(null, actor, "OpenApiSourceCreated", "OpenApiSource", source.code(), null, "SUCCESS", null);
    }

    @Override @Transactional
    public void save(OpenApiSource source, String actor) {
        var s = source.settings();
        if (sql.update("""
                UPDATE ravel_openapi_source SET display_name=?,document_url=?,service_name=?,allowed_host=?,
                    enabled=?,credential_secret_ref=?,updated_by=?,updated_at=now(),revision=?,
                    last_sync_status='NEVER',last_sync_error=NULL,document_checksum=NULL,last_synced_at=NULL,
                    deleted_at=CASE WHEN ? THEN now() ELSE NULL END
                 WHERE source_code=? AND revision=? AND deleted_at IS NULL
                """, s.displayName(), s.documentUrl(), s.serviceName(), s.address().getHost(),
                s.enabled() && !source.deleted(), s.credentialSecretRef(), actor, source.version(),
                source.deleted(), source.code(), source.version()-1) != 1) throw ApiRouteViolation.conflict();
        audit.append(null, actor, source.deleted() ? "OpenApiSourceDeleted" : "OpenApiSourceUpdated",
                "OpenApiSource", source.code(), null, "SUCCESS", null);
    }

    @Override @Transactional
    public void synchronizedDocument(OpenApiSource source, String checksum, String actor) {
        if (sql.update("""
                UPDATE ravel_openapi_source SET document_checksum=?,last_sync_status='SUCCEEDED',last_sync_error=NULL,
                       last_synced_at=now(),updated_at=now(),updated_by=?,revision=revision+1
                 WHERE source_code=? AND revision=? AND deleted_at IS NULL
                """, checksum, actor, source.code(), source.version()) != 1) throw ApiRouteViolation.conflict();
        audit.append(null, actor, "OpenApiCatalogSynced", "OpenApiSource", source.code(), null, "SUCCESS", null);
    }

    @Override @Transactional
    public void recordFailure(OpenApiSource source, String errorCode, String actor) {
        sql.update("""
                UPDATE ravel_openapi_source SET last_sync_status='FAILED',last_sync_error=?,updated_at=now(),updated_by=?
                 WHERE source_code=? AND revision=? AND deleted_at IS NULL
                """, errorCode, actor, source.code(), source.version());
        audit.append(null, actor, "OpenApiCatalogSyncFailed", "OpenApiSource", source.code(), null, "FAILURE", errorCode);
    }
}
