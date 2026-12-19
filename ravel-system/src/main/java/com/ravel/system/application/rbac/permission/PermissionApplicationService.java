package com.ravel.system.application.rbac.permission;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ravel.common.exception.RavelException;
import com.ravel.security.context.TenantContext;
import com.ravel.system.application.rbac.RbacApplicationService;
import com.ravel.system.domain.iam.*;
import com.ravel.system.infrastructure.persistence.PermissionPO;
import com.ravel.system.infrastructure.persistence.RolePO;
import com.ravel.system.infrastructure.persistence.mapper.PermissionMapper;
import com.ravel.system.infrastructure.persistence.mapper.RbacRelationMapper;
import com.ravel.system.infrastructure.persistence.mapper.RoleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PermissionApplicationService {
    private final PermissionMapper permissions;
    private final RoleMapper roles;
    private final RbacRelationMapper relations;

    public PermissionApplicationService(PermissionMapper permissions, RoleMapper roles,
                                        RbacRelationMapper relations) {
        this.permissions = permissions;
        this.roles = roles;
        this.relations = relations;
    }

    private String tenantId() {
        return TenantContext.requireTenantId();
    }

    public List<PermissionPO> listPermissions() {
        return permissions.selectList(new LambdaQueryWrapper<PermissionPO>()
                .eq(PermissionPO::getTenantId, tenantId())
                .isNull(PermissionPO::getDeletedAt)
                .orderByAsc(PermissionPO::getPermissionType)
                .orderByAsc(PermissionPO::getPermissionCode));
    }

    @Transactional
    public PermissionPO savePermission(RbacApplicationService.PermissionCommand command) {
        PermissionType type = PermissionType.valueOf(command.permissionType().toUpperCase());
        RowPermissionPolicy rowPolicy = command.rowPolicyMode() == null ? null
                : new RowPermissionPolicy(RowPermissionPolicy.Mode.valueOf(command.rowPolicyMode().toUpperCase()),
                command.rowPolicyExpression());
        FieldMaskPolicy fieldPolicy = command.fieldName() == null ? null
                : new FieldMaskPolicy(command.fieldName(), FieldMaskStrategy.valueOf(command.fieldMaskStrategy().toUpperCase()),
                command.fieldMaskPrefix(), command.fieldMaskSuffix(), command.fieldMaskReplacement());
        String tenant = tenantId();
        PermissionGrant grant = new PermissionGrant(tenant, command.permissionCode(), type,
                command.resourceCode(), command.actionCode(), rowPolicy, fieldPolicy);
        grant.ensureTenant(tenant);
        PermissionPO permission = new PermissionPO();
        permission.setTenantId(tenant);
        permission.setPermissionCode(command.permissionCode());
        permission.setPermissionType(type.name());
        permission.setResourceCode(command.resourceCode());
        permission.setActionCode(command.actionCode());
        permission.setRowPolicyMode(rowPolicy == null ? null : rowPolicy.mode().name());
        permission.setRowPolicyExpression(rowPolicy == null ? null : rowPolicy.expression());
        permission.setFieldName(fieldPolicy == null ? null : fieldPolicy.fieldName());
        permission.setFieldMaskStrategy(fieldPolicy == null ? null : fieldPolicy.strategy().name());
        permission.setFieldMaskPrefix(fieldPolicy == null ? null : fieldPolicy.visiblePrefix());
        permission.setFieldMaskSuffix(fieldPolicy == null ? null : fieldPolicy.visibleSuffix());
        permission.setFieldMaskReplacement(fieldPolicy == null ? null : fieldPolicy.replacement());
        permission.setStatus("ACTIVE");
        permissions.insert(permission);
        return permission;
    }

    @Transactional
    public void assignRolePermissions(Long roleId, List<Long> permissionIds) {
        String tenant = tenantId();
        RolePO role = roles.selectOne(new LambdaQueryWrapper<RolePO>()
                .eq(RolePO::getTenantId, tenant)
                .eq(RolePO::getId, roleId)
                .isNull(RolePO::getDeletedAt));
        if (role == null) {
            throw new RavelException("ROLE_NOT_FOUND", "Role not found");
        }
        relations.deleteRolePermissions(tenant, roleId);
        for (Long permissionId : permissionIds == null ? List.<Long>of() : permissionIds) {
            PermissionPO permission = permissions.selectOne(new LambdaQueryWrapper<PermissionPO>()
                    .eq(PermissionPO::getTenantId, tenant)
                    .eq(PermissionPO::getId, permissionId)
                    .isNull(PermissionPO::getDeletedAt)
                    .eq(PermissionPO::getStatus, "ACTIVE"));
            if (permission == null) {
                throw new RavelException("PERMISSION_NOT_FOUND", "Permission does not belong to this tenant");
            }
            relations.insertRolePermission(tenant, roleId, permissionId);
        }
    }
}
