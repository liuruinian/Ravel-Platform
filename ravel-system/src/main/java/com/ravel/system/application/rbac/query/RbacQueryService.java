package com.ravel.system.application.rbac.query;

import com.ravel.security.context.TenantContext;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RbacQueryService {
    private final RbacQueryRepository repository;

    public RbacQueryService(RbacQueryRepository repository) {
        this.repository = repository;
    }

    private String tenantId() {
        return TenantContext.requireTenantId();
    }

    public List<UserView> listUsers() {
        return repository.listUsers(tenantId());
    }

    public List<OrganizationView> listOrganizations() {
        return repository.listOrganizations(tenantId());
    }

    public List<RoleView> listRoles() {
        return repository.listRoles(tenantId());
    }

    public List<MenuView> listMenus() {
        return repository.listMenus(tenantId());
    }

    public List<PermissionView> listPermissions() {
        return repository.listPermissions(tenantId());
    }

    public List<ProductPackageView> listPackages() {
        return repository.listPackages();
    }

    public TenantPackageView currentPackage() {
        return repository.currentPackage(tenantId());
    }
}
