package com.ravel.system.application.rbac.query;

import com.ravel.system.infrastructure.persistence.RolePO;

public record RoleView(Long id, String code, String name, String description, String status) {
    public static RoleView from(RolePO role) {
        return new RoleView(role.getId(), role.getCode(), role.getName(), role.getDescription(), role.getStatus());
    }
}
