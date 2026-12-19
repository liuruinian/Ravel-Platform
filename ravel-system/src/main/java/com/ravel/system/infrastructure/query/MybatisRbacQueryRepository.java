package com.ravel.system.infrastructure.query;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ravel.system.application.rbac.query.*;
import com.ravel.system.infrastructure.persistence.*;
import com.ravel.system.infrastructure.persistence.mapper.*;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MybatisRbacQueryRepository implements RbacQueryRepository {
    private final UserMapper users;
    private final OrganizationMapper organizations;
    private final RoleMapper roles;
    private final MenuMapper menus;
    private final PermissionMapper permissions;
    private final ProductPackageMapper packages;
    private final TenantPackageMapper tenantPackages;

    public MybatisRbacQueryRepository(UserMapper users, OrganizationMapper organizations, RoleMapper roles,
                                      MenuMapper menus, PermissionMapper permissions,
                                      ProductPackageMapper packages, TenantPackageMapper tenantPackages) {
        this.users = users;
        this.organizations = organizations;
        this.roles = roles;
        this.menus = menus;
        this.permissions = permissions;
        this.packages = packages;
        this.tenantPackages = tenantPackages;
    }

    @Override
    public List<UserView> listUsers(String tenantId) {
        return users.selectList(new LambdaQueryWrapper<UserPO>()
                        .eq(UserPO::getTenantId, tenantId)
                        .isNull(UserPO::getDeletedAt)
                        .orderByDesc(UserPO::getId))
                .stream().map(UserView::from).toList();
    }

    @Override
    public List<OrganizationView> listOrganizations(String tenantId) {
        return organizations.selectList(new LambdaQueryWrapper<OrganizationPO>()
                        .eq(OrganizationPO::getTenantId, tenantId)
                        .isNull(OrganizationPO::getDeletedAt)
                        .orderByAsc(OrganizationPO::getSortOrder))
                .stream().map(OrganizationView::from).toList();
    }

    @Override
    public List<RoleView> listRoles(String tenantId) {
        return roles.selectList(new LambdaQueryWrapper<RolePO>()
                        .eq(RolePO::getTenantId, tenantId)
                        .isNull(RolePO::getDeletedAt)
                        .orderByAsc(RolePO::getId))
                .stream().map(RoleView::from).toList();
    }

    @Override
    public List<MenuView> listMenus(String tenantId) {
        return menus.selectList(new LambdaQueryWrapper<MenuPO>()
                        .eq(MenuPO::getTenantId, tenantId)
                        .isNull(MenuPO::getDeletedAt)
                        .orderByAsc(MenuPO::getSortOrder))
                .stream().map(MenuView::from).toList();
    }

    @Override
    public List<PermissionView> listPermissions(String tenantId) {
        return permissions.selectList(new LambdaQueryWrapper<PermissionPO>()
                        .eq(PermissionPO::getTenantId, tenantId)
                        .isNull(PermissionPO::getDeletedAt)
                        .orderByAsc(PermissionPO::getPermissionType)
                        .orderByAsc(PermissionPO::getPermissionCode))
                .stream().map(PermissionView::from).toList();
    }

    @Override
    public List<ProductPackageView> listPackages() {
        return packages.selectList(new LambdaQueryWrapper<ProductPackagePO>()
                        .eq(ProductPackagePO::getStatus, "ACTIVE")
                        .orderByAsc(ProductPackagePO::getId))
                .stream().map(ProductPackageView::from).toList();
    }

    @Override
    public TenantPackageView currentPackage(String tenantId) {
        TenantPackagePO assignment = tenantPackages.selectOne(new LambdaQueryWrapper<TenantPackagePO>()
                .eq(TenantPackagePO::getTenantId, tenantId)
                .isNull(TenantPackagePO::getDeletedAt));
        return TenantPackageView.from(assignment);
    }
}
