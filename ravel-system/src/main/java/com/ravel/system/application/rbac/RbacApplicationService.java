package com.ravel.system.application.rbac;

import com.ravel.system.application.rbac.menu.MenuApplicationService;
import com.ravel.system.application.rbac.organization.OrganizationApplicationService;
import com.ravel.system.application.rbac.permission.PermissionApplicationService;
import com.ravel.system.application.rbac.role.RoleApplicationService;
import com.ravel.system.application.rbac.subscription.SubscriptionApplicationService;
import com.ravel.system.application.rbac.user.UserApplicationService;
import com.ravel.system.infrastructure.persistence.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * Compatibility facade for the original HTTP adapter. Business capabilities
 * are now separated into resource-specific application services.
 */
@Service
public class RbacApplicationService {
    private final UserApplicationService users;
    private final OrganizationApplicationService organizations;
    private final RoleApplicationService roles;
    private final MenuApplicationService menus;
    private final PermissionApplicationService permissions;
    private final SubscriptionApplicationService subscriptions;

    public RbacApplicationService(UserApplicationService users,
                                  OrganizationApplicationService organizations,
                                  RoleApplicationService roles,
                                  MenuApplicationService menus,
                                  PermissionApplicationService permissions,
                                  SubscriptionApplicationService subscriptions) {
        this.users = users;
        this.organizations = organizations;
        this.roles = roles;
        this.menus = menus;
        this.permissions = permissions;
        this.subscriptions = subscriptions;
    }

    public List<UserPO> listUsers() {
        return users.listUsers();
    }

    public UserPO createUser(UserCommand command) {
        return users.createUser(command);
    }

    public UserPO updateUser(Long id, UserCommand command) {
        return users.updateUser(id, command);
    }

    public void deleteUser(Long id) {
        users.deleteUser(id);
    }

    public void assignUserRoles(Long userId, List<Long> roleIds) {
        users.assignUserRoles(userId, roleIds);
    }

    public List<Long> listUserRoleIds(Long userId) {
        return users.listRoleIds(userId);
    }

    public List<OrganizationPO> listOrganizations() {
        return organizations.listOrganizations();
    }

    public OrganizationPO saveOrganization(OrganizationCommand command) {
        return organizations.saveOrganization(command);
    }

    public void deleteOrganization(Long id) {
        organizations.deleteOrganization(id);
    }

    public List<RolePO> listRoles() {
        return roles.listRoles();
    }

    public RolePO saveRole(RoleCommand command) {
        return roles.saveRole(command);
    }

    public void deleteRole(Long id) {
        roles.deleteRole(id);
    }

    public void assignRoleMenus(Long roleId, List<Long> menuIds) {
        roles.assignRoleMenus(roleId, menuIds);
    }

    public List<Long> listRoleMenuIds(Long roleId) {
        return roles.listMenuIds(roleId);
    }

    public void assignRolePermissions(Long roleId, List<Long> permissionIds) {
        permissions.assignRolePermissions(roleId, permissionIds);
    }

    public List<Long> listRolePermissionIds(Long roleId) {
        return roles.listPermissionIds(roleId);
    }

    public List<MenuPO> listMenus() {
        return menus.listMenus();
    }

    public MenuPO saveMenu(MenuCommand command) {
        return menus.saveMenu(command);
    }

    public MenuPO updateMenu(Long id, MenuCommand command) {
        return menus.updateMenu(id, command);
    }

    public void deleteMenu(Long id) {
        menus.deleteMenu(id);
    }

    public List<PermissionPO> listPermissions() {
        return permissions.listPermissions();
    }

    public PermissionPO savePermission(PermissionCommand command) {
        return permissions.savePermission(command);
    }

    public List<ProductPackagePO> listPackages() {
        return subscriptions.listPackages();
    }

    public ProductPackagePO savePackage(ProductPackageCommand command) {
        return subscriptions.savePackage(command);
    }

    public TenantPackagePO assignPackage(Long packageId) {
        return subscriptions.assignPackage(packageId);
    }

    public TenantPackagePO currentPackage() {
        return subscriptions.currentPackage();
    }

    public record UserCommand(String username, String password, String displayName, String email, String phone,
                              String status, Long orgId) {
    }

    public record OrganizationCommand(String name, Long parentId, Integer sortOrder) {
    }

    public record RoleCommand(String code, String name, String description) {
    }

    public record MenuCommand(Long parentId, String name, String path, String component, String permission,
                              String menuType, String icon, Integer sortOrder, Boolean visible) {
    }

    public record ProductPackageCommand(String code, String name, String description, BigDecimal price,
                                        String currency, String quotaJson) {
    }

    public record PermissionCommand(String permissionCode, String permissionType, String resourceCode,
                                    String actionCode, String rowPolicyMode, String rowPolicyExpression,
                                    String fieldName, String fieldMaskStrategy, Integer fieldMaskPrefix,
                                    Integer fieldMaskSuffix, String fieldMaskReplacement) {
    }
}
