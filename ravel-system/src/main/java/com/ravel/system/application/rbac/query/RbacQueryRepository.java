package com.ravel.system.application.rbac.query;

import java.util.List;

public interface RbacQueryRepository {
    List<UserView> listUsers(String tenantId);

    List<OrganizationView> listOrganizations(String tenantId);

    List<RoleView> listRoles(String tenantId);

    List<MenuView> listMenus(String tenantId);

    List<PermissionView> listPermissions(String tenantId);

    List<ProductPackageView> listPackages();

    TenantPackageView currentPackage(String tenantId);
}
