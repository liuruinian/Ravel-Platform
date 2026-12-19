package com.ravel.auth.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserAccountMapper extends BaseMapper<UserAccountPO> {
    @Select("SELECT u.id, u.tenant_id, u.username, u.password_hash, u.display_name, u.email, u.phone, u.status, u.org_id, u.last_login_at, u.deleted_at "
            + "FROM ravel_user u JOIN ravel_tenant t ON t.id = u.tenant_id "
            + "WHERE u.tenant_id = #{tenantId} AND u.username = #{username} "
            + "AND u.deleted_at IS NULL AND t.deleted_at IS NULL AND t.status = 'ACTIVE' LIMIT 1")
    UserAccountPO findByTenantAndUsername(@Param("tenantId") String tenantId, @Param("username") String username);

    @Select("SELECT status FROM ravel_tenant WHERE id = #{tenantId} AND deleted_at IS NULL LIMIT 1")
    String findTenantStatus(@Param("tenantId") String tenantId);

    @Select("SELECT CASE WHEN tp.status = 'ACTIVE' AND (tp.expires_at IS NULL OR tp.expires_at > CURRENT_TIMESTAMP) "
            + "THEN TRUE ELSE FALSE END FROM ravel_tenant_package tp "
            + "WHERE tp.tenant_id = #{tenantId} AND tp.deleted_at IS NULL LIMIT 1")
    Boolean isSubscriptionLoginAllowed(@Param("tenantId") String tenantId);

    @Select("SELECT DISTINCT r.code FROM ravel_role r JOIN ravel_user_role ur ON ur.role_id = r.id AND ur.tenant_id = r.tenant_id "
            + "WHERE ur.tenant_id = #{tenantId} AND ur.user_id = #{userId} AND r.status = 'ACTIVE' AND r.deleted_at IS NULL")
    List<String> findRoleCodes(@Param("tenantId") String tenantId, @Param("userId") Long userId);

    @Select("SELECT permission_code FROM ("
            + "SELECT DISTINCT m.permission AS permission_code FROM ravel_menu m "
            + "JOIN ravel_role_menu rm ON rm.menu_id = m.id AND rm.tenant_id = m.tenant_id "
            + "JOIN ravel_user_role ur ON ur.role_id = rm.role_id AND ur.tenant_id = rm.tenant_id "
            + "JOIN ravel_role r ON r.id = ur.role_id AND r.tenant_id = ur.tenant_id AND r.status = 'ACTIVE' AND r.deleted_at IS NULL "
            + "WHERE ur.tenant_id = #{tenantId} AND ur.user_id = #{userId} AND m.permission IS NOT NULL AND m.permission <> '' AND m.status = 'ACTIVE' AND m.deleted_at IS NULL "
            + "UNION "
            + "SELECT DISTINCT p.permission_code FROM ravel_permission p "
            + "JOIN ravel_role_permission rp ON rp.permission_id = p.id AND rp.tenant_id = p.tenant_id "
            + "JOIN ravel_user_role ur2 ON ur2.role_id = rp.role_id AND ur2.tenant_id = rp.tenant_id "
            + "JOIN ravel_role r2 ON r2.id = ur2.role_id AND r2.tenant_id = ur2.tenant_id AND r2.status = 'ACTIVE' AND r2.deleted_at IS NULL "
            + "WHERE ur2.tenant_id = #{tenantId} AND ur2.user_id = #{userId} AND p.status = 'ACTIVE' AND p.deleted_at IS NULL"
            + ") effective_permissions")
    List<String> findPermissions(@Param("tenantId") String tenantId, @Param("userId") Long userId);
}
