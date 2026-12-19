package com.ravel.system.application.rbac.role;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ravel.common.exception.RavelException;
import com.ravel.security.context.TenantContext;
import com.ravel.system.application.rbac.RbacApplicationService;
import com.ravel.system.infrastructure.persistence.MenuPO;
import com.ravel.system.infrastructure.persistence.PermissionPO;
import com.ravel.system.infrastructure.persistence.RolePO;
import com.ravel.system.infrastructure.persistence.mapper.MenuMapper;
import com.ravel.system.infrastructure.persistence.mapper.PermissionMapper;
import com.ravel.system.infrastructure.persistence.mapper.RbacRelationMapper;
import com.ravel.system.infrastructure.persistence.mapper.RoleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class RoleApplicationService {
    private final RoleMapper roles;
    private final MenuMapper menus;
    private final PermissionMapper permissions;
    private final RbacRelationMapper relations;

    public RoleApplicationService(RoleMapper roles, MenuMapper menus, PermissionMapper permissions,
                                  RbacRelationMapper relations) {
        this.roles = roles;
        this.menus = menus;
        this.permissions = permissions;
        this.relations = relations;
    }

    private String tenantId() {
        return TenantContext.requireTenantId();
    }

    public List<RolePO> listRoles() {
        return roles.selectList(new LambdaQueryWrapper<RolePO>()
                .eq(RolePO::getTenantId, tenantId())
                .isNull(RolePO::getDeletedAt)
                .orderByAsc(RolePO::getId));
    }

    @Transactional
    public RolePO saveRole(RbacApplicationService.RoleCommand command) {
        String tenant = tenantId();
        if (roles.selectOne(new LambdaQueryWrapper<RolePO>()
                .eq(RolePO::getTenantId, tenant)
                .eq(RolePO::getCode, command.code())
                .isNull(RolePO::getDeletedAt)) != null) {
            throw new RavelException("ROLE_ALREADY_EXISTS", "Role code already exists in this tenant");
        }
        RolePO role = new RolePO();
        role.setTenantId(tenant);
        role.setCode(command.code());
        role.setName(command.name());
        role.setDescription(command.description());
        role.setStatus("ACTIVE");
        roles.insert(role);
        return role;
    }

    @Transactional
    public void deleteRole(Long id) {
        RolePO role = findRole(id);
        role.setStatus("DELETED");
        role.setDeletedAt(Instant.now());
        roles.updateById(role);
    }

    @Transactional
    public void assignRoleMenus(Long roleId, List<Long> menuIds) {
        RolePO role = findRole(roleId);
        String tenant = tenantId();
        relations.deleteRoleMenus(tenant, role.getId());
        for (Long menuId : menuIds == null ? List.<Long>of() : menuIds) {
            MenuPO menu = menus.selectOne(new LambdaQueryWrapper<MenuPO>()
                    .eq(MenuPO::getTenantId, tenant)
                    .eq(MenuPO::getId, menuId)
                    .isNull(MenuPO::getDeletedAt)
                    .eq(MenuPO::getStatus, "ACTIVE"));
            if (menu == null) {
                throw new RavelException("MENU_NOT_FOUND", "Menu does not belong to this tenant");
            }
            relations.insertRoleMenu(tenant, role.getId(), menu.getId());
        }
    }

    @Transactional
    public void assignRolePermissions(Long roleId, List<Long> permissionIds) {
        RolePO role = findRole(roleId);
        String tenant = tenantId();
        relations.deleteRolePermissions(tenant, role.getId());
        for (Long permissionId : permissionIds == null ? List.<Long>of() : permissionIds) {
            PermissionPO permission = permissions.selectOne(new LambdaQueryWrapper<PermissionPO>()
                    .eq(PermissionPO::getTenantId, tenant)
                    .eq(PermissionPO::getId, permissionId)
                    .isNull(PermissionPO::getDeletedAt)
                    .eq(PermissionPO::getStatus, "ACTIVE"));
            if (permission == null) {
                throw new RavelException("PERMISSION_NOT_FOUND", "Permission does not belong to this tenant");
            }
            relations.insertRolePermission(tenant, role.getId(), permission.getId());
        }
    }

    public List<Long> listPermissionIds(Long roleId) {
        RolePO role = findRole(roleId);
        return relations.findPermissionIdsByRole(tenantId(), role.getId());
    }

    public List<Long> listMenuIds(Long roleId) {
        RolePO role = findRole(roleId);
        return relations.findMenuIdsByRole(tenantId(), role.getId());
    }

    private RolePO findRole(Long id) {
        RolePO role = roles.selectOne(new LambdaQueryWrapper<RolePO>()
                .eq(RolePO::getTenantId, tenantId())
                .eq(RolePO::getId, id)
                .isNull(RolePO::getDeletedAt));
        if (role == null) {
            throw new RavelException("ROLE_NOT_FOUND", "Role not found");
        }
        return role;
    }
}
