package com.ravel.system.application.rbac.query;

import com.ravel.system.infrastructure.persistence.OrganizationPO;

public record OrganizationView(Long id, Long parentId, String name, String status, Integer sortOrder) {
    public static OrganizationView from(OrganizationPO organization) {
        return new OrganizationView(organization.getId(), organization.getParentId(), organization.getName(),
                organization.getStatus(), organization.getSortOrder());
    }
}
