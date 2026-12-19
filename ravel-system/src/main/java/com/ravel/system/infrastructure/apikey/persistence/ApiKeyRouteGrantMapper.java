package com.ravel.system.infrastructure.apikey.persistence;

import org.apache.ibatis.annotations.*;
import java.util.List;
import java.util.Set;

@Mapper
public interface ApiKeyRouteGrantMapper {
    @Select("""
            SELECT grant_version FROM apisix_ak_custom_binds
             WHERE tenant_id=#{tenantId} AND id=#{apiKeyId} AND del_flag='0' FOR UPDATE
            """)
    Long lockVersion(String tenantId, long apiKeyId);

    @Select("""
            <script>SELECT id FROM ravel_api_route_catalog WHERE del_flag='0' AND status='ACTIVE' AND id IN
            <foreach collection="routeIds" item="route" open="(" separator="," close=")">#{route}</foreach>
            ORDER BY id FOR SHARE</script>
            """)
    Set<Long> lockActiveRoutes(List<Long> routeIds);

    @Update("""
            UPDATE apisix_ak_custom_binds SET grant_version=#{version},update_by=#{operator},update_time=CURRENT_TIMESTAMP
             WHERE tenant_id=#{tenantId} AND id=#{apiKeyId} AND grant_version=#{version}-1 AND del_flag='0'
            """)
    int advance(String tenantId, long apiKeyId, long version, String operator);

    @Update("""
            UPDATE ravel_api_key_route_grant SET status='REVOKED',del_flag='1',revoked_at=CURRENT_TIMESTAMP
             WHERE tenant_id=#{tenantId} AND api_key_id=#{apiKeyId} AND del_flag='0'
            """)
    int revoke(String tenantId, long apiKeyId);

    @Insert("""
            <script>INSERT INTO ravel_api_key_route_grant (tenant_id,api_key_id,route_id,grant_version,granted_by)
            VALUES <foreach collection="routeIds" item="route" separator=",">
            (#{tenantId},#{apiKeyId},#{route},#{version},#{operator})</foreach></script>
            """)
    void grant(String tenantId, long apiKeyId, List<Long> routeIds, long version, String operator);

    String ACTIVE = """
             FROM ravel_api_key_route_grant g JOIN ravel_api_route_catalog r ON r.id=g.route_id
             WHERE g.tenant_id=#{tenantId} AND g.api_key_id=#{apiKeyId} AND g.del_flag='0'
               AND g.status='ACTIVE' AND r.del_flag='0' AND r.status='ACTIVE'
            """;

    @Select("SELECT r.route_code " + ACTIVE + " ORDER BY r.route_code")
    List<String> activeRouteCodes(String tenantId, long apiKeyId);

    @Select("SELECT r.id " + ACTIVE + " ORDER BY r.id")
    List<Long> activeRouteIds(String tenantId, long apiKeyId);

    @Select("""
            SELECT tenant_active, subscription_active, user_active FROM ravel_api_key_state
             WHERE tenant_id=#{tenantId} AND id=#{apiKeyId}
            """)
    com.ravel.system.domain.apikey.model.ApiKeyAccess access(String tenantId, long apiKeyId);
}
