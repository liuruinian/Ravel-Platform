package com.ravel.system.domain.iam;

import java.util.Objects;

public record PermissionGrant(String tenantId, String permissionCode, PermissionType type,
                              String resourceCode, String actionCode,
                              RowPermissionPolicy rowPolicy, FieldMaskPolicy fieldMaskPolicy) {
    public PermissionGrant {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(permissionCode, "permissionCode");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(resourceCode, "resourceCode");
        if (type == PermissionType.ROW && rowPolicy == null) {
            throw new IllegalArgumentException("Row permission requires a row policy");
        }
        if (type == PermissionType.FIELD && fieldMaskPolicy == null) {
            throw new IllegalArgumentException("Field permission requires a field mask policy");
        }
    }

    public void ensureTenant(String expectedTenantId) {
        if (!tenantId.equals(expectedTenantId)) {
            throw new IllegalArgumentException("Permission does not belong to the current tenant");
        }
    }
}
