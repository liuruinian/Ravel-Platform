package com.ravel.system.infrastructure.persistence.mapper;

import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface RbacRelationMapper {
    @Select("SELECT role_id FROM ravel_user_role WHERE tenant_id=#{tenantId} AND user_id=#{userId}")
    List<Long> findRoleIdsByUser(@Param("tenantId") String tenantId, @Param("userId") Long userId);

    @Select("SELECT menu_id FROM ravel_role_menu WHERE tenant_id=#{tenantId} AND role_id=#{roleId}")
    List<Long> findMenuIdsByRole(@Param("tenantId") String tenantId, @Param("roleId") Long roleId);

    @Select("SELECT permission_id FROM ravel_role_permission WHERE tenant_id=#{tenantId} AND role_id=#{roleId}")
    List<Long> findPermissionIdsByRole(@Param("tenantId") String tenantId, @Param("roleId") Long roleId);

    @Delete("DELETE FROM ravel_user_role WHERE tenant_id=#{tenantId} AND user_id=#{userId}")
    int deleteUserRoles(@Param("tenantId") String tenantId, @Param("userId") Long userId);

    @Insert("INSERT INTO ravel_user_role(tenant_id,user_id,role_id) VALUES(#{tenantId},#{userId},#{roleId})")
    int insertUserRole(@Param("tenantId") String tenantId, @Param("userId") Long userId, @Param("roleId") Long roleId);

    @Delete("DELETE FROM ravel_role_menu WHERE tenant_id=#{tenantId} AND role_id=#{roleId}")
    int deleteRoleMenus(@Param("tenantId") String tenantId, @Param("roleId") Long roleId);

    @Insert("INSERT INTO ravel_role_menu(tenant_id,role_id,menu_id) VALUES(#{tenantId},#{roleId},#{menuId})")
    int insertRoleMenu(@Param("tenantId") String tenantId, @Param("roleId") Long roleId, @Param("menuId") Long menuId);

    @Delete("DELETE FROM ravel_role_permission WHERE tenant_id=#{tenantId} AND role_id=#{roleId}")
    int deleteRolePermissions(@Param("tenantId") String tenantId, @Param("roleId") Long roleId);

    @Insert("INSERT INTO ravel_role_permission(tenant_id,role_id,permission_id) VALUES(#{tenantId},#{roleId},#{permissionId})")
    int insertRolePermission(@Param("tenantId") String tenantId, @Param("roleId") Long roleId, @Param("permissionId") Long permissionId);
}
