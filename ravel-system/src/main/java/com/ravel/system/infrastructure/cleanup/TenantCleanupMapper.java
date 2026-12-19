package com.ravel.system.infrastructure.cleanup;

import com.ravel.system.infrastructure.persistence.TenantPO;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * Physical cleanup statements for tenants whose retention window has elapsed.
 */
@Mapper
public interface TenantCleanupMapper {
    @Select("SELECT * FROM ravel_tenant WHERE status = 'DELETED' "
            + "AND purge_after IS NOT NULL AND purge_after <= CURRENT_TIMESTAMP "
            + "AND NOT EXISTS (SELECT 1 FROM ravel_gateway_sync_state s WHERE s.tenant_id=ravel_tenant.id "
            + "AND s.aggregate_type='ApiKey' AND s.sync_status<>'SUCCEEDED') "
            + "AND NOT EXISTS (SELECT 1 FROM ravel_api_key_watch w JOIN apisix_ak_custom_binds k ON w.id=k.id "
            + "WHERE w.tenant_id=ravel_tenant.id AND k.watched_access IS DISTINCT FROM w.signature) "
            + "ORDER BY purge_after, id LIMIT #{limit} FOR UPDATE SKIP LOCKED")
    List<TenantPO> selectDueTenants(@Param("limit") int limit);

    @Delete("DELETE FROM ravel_role_permission WHERE tenant_id = #{tenantId}")
    int deleteRolePermissions(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_user_role WHERE tenant_id = #{tenantId}")
    int deleteUserRoles(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_role_menu WHERE tenant_id = #{tenantId}")
    int deleteRoleMenus(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_api_key_route_grant WHERE tenant_id=#{tenantId}")
    int purgeApiKeyGrants(String tenantId);

    // Keep the globally reserved AppKey. No customer data or recoverable secret survives retention.
    @Update("""
            UPDATE apisix_ak_custom_binds SET status=0,del_flag='1',user_id=NULL,bind_status=0,bind_by='',
                   bind_time=NULL,unbind_time=NULL,customer_code=id::text,customer_name='',customer_type='',
                   contact_person='',contact_phone='',contact_email='',region='',remark='',ext_json=NULL,
                   secret_key='AK:removed',create_by='',update_by='',version=version+1,watched_access=NULL
             WHERE tenant_id=#{tenantId}
            """)
    int anonymizeApiKeys(String tenantId);

    @Delete("DELETE FROM ravel_outbox_event WHERE tenant_id = #{tenantId}")
    int deleteOutboxEvents(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_inbox_event WHERE tenant_id = #{tenantId}")
    int deleteInboxEvents(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_permission WHERE tenant_id = #{tenantId}")
    int deletePermissions(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_tenant_package WHERE tenant_id = #{tenantId}")
    int deleteTenantPackage(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_tenant_quota_usage WHERE tenant_id = #{tenantId}")
    int deleteQuotaUsage(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_user WHERE tenant_id = #{tenantId}")
    int deleteUsers(@Param("tenantId") String tenantId);

    @Update("UPDATE ravel_org SET parent_id = NULL WHERE tenant_id = #{tenantId}")
    int clearOrganizationParents(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_org WHERE tenant_id = #{tenantId}")
    int deleteOrganizations(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_role WHERE tenant_id = #{tenantId}")
    int deleteRoles(@Param("tenantId") String tenantId);

    @Update("UPDATE ravel_menu SET parent_id = NULL WHERE tenant_id = #{tenantId}")
    int clearMenuParents(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_menu WHERE tenant_id = #{tenantId}")
    int deleteMenus(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_tenant_setting WHERE tenant_id = #{tenantId}")
    int deleteSettings(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_tenant WHERE id = #{tenantId} AND status = 'DELETED'")
    int deleteTenant(@Param("tenantId") String tenantId);
}
