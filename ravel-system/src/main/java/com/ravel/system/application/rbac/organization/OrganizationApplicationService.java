package com.ravel.system.application.rbac.organization;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ravel.common.exception.RavelException;
import com.ravel.security.context.TenantContext;
import com.ravel.system.application.rbac.RbacApplicationService;
import com.ravel.system.infrastructure.persistence.OrganizationPO;
import com.ravel.system.infrastructure.persistence.mapper.OrganizationMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class OrganizationApplicationService {
    private final OrganizationMapper organizations;

    public OrganizationApplicationService(OrganizationMapper organizations) {
        this.organizations = organizations;
    }

    private String tenantId() {
        return TenantContext.requireTenantId();
    }

    public List<OrganizationPO> listOrganizations() {
        return organizations.selectList(new LambdaQueryWrapper<OrganizationPO>()
                .eq(OrganizationPO::getTenantId, tenantId())
                .isNull(OrganizationPO::getDeletedAt)
                .orderByAsc(OrganizationPO::getSortOrder));
    }

    @Transactional
    public OrganizationPO saveOrganization(RbacApplicationService.OrganizationCommand command) {
        String tenant = tenantId();
        if (command.parentId() != null) {
            OrganizationPO parent = organizations.selectOne(new LambdaQueryWrapper<OrganizationPO>()
                    .eq(OrganizationPO::getTenantId, tenant)
                    .eq(OrganizationPO::getId, command.parentId())
                    .eq(OrganizationPO::getStatus, "ACTIVE")
                    .isNull(OrganizationPO::getDeletedAt));
            if (parent == null) {
                throw new RavelException("PARENT_ORG_NOT_FOUND", "Parent organization does not belong to this tenant");
            }
        }
        OrganizationPO organization = new OrganizationPO();
        organization.setTenantId(tenant);
        organization.setName(command.name());
        organization.setParentId(command.parentId());
        organization.setSortOrder(command.sortOrder() == null ? 0 : command.sortOrder());
        organization.setStatus("ACTIVE");
        organizations.insert(organization);
        return organization;
    }

    @Transactional
    public void deleteOrganization(Long id) {
        OrganizationPO organization = findOrganization(id);
        organization.setStatus("DELETED");
        organization.setDeletedAt(Instant.now());
        organizations.updateById(organization);
    }

    private OrganizationPO findOrganization(Long id) {
        OrganizationPO organization = organizations.selectOne(new LambdaQueryWrapper<OrganizationPO>()
                .eq(OrganizationPO::getTenantId, tenantId())
                .eq(OrganizationPO::getId, id)
                .isNull(OrganizationPO::getDeletedAt));
        if (organization == null) {
            throw new RavelException("ORG_NOT_FOUND", "Organization not found");
        }
        return organization;
    }
}
