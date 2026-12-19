package com.ravel.system.application.rbac.query;

import com.ravel.system.infrastructure.persistence.PermissionPO;

public record PermissionView(Long id, String permissionCode, String permissionType, String resourceCode,
                             String actionCode, String rowPolicyMode, String rowPolicyExpression,
                             String fieldName, String fieldMaskStrategy, Integer fieldMaskPrefix,
                             Integer fieldMaskSuffix, String fieldMaskReplacement, String status) {
    public static PermissionView from(PermissionPO permission) {
        return new PermissionView(permission.getId(), permission.getPermissionCode(), permission.getPermissionType(),
                permission.getResourceCode(), permission.getActionCode(), permission.getRowPolicyMode(),
                permission.getRowPolicyExpression(), permission.getFieldName(), permission.getFieldMaskStrategy(),
                permission.getFieldMaskPrefix(), permission.getFieldMaskSuffix(), permission.getFieldMaskReplacement(),
                permission.getStatus());
    }
}
