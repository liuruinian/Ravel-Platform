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
            + "ORDER BY purge_after, id LIMIT #{limit}")
    List<TenantPO> selectDueTenants(@Param("limit") int limit);

    @Delete("DELETE FROM ravel_role_permission WHERE tenant_id = #{tenantId}")
    int deleteRolePermissions(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_user_role WHERE tenant_id = #{tenantId}")
    int deleteUserRoles(@Param("tenantId") String tenantId);

    @Delete("DELETE FROM ravel_role_menu WHERE tenant_id = #{tenantId}")
    int deleteRoleMenus(@Param("tenantId") String tenantId);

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
