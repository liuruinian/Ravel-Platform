package com.ravel.system.adapter.web;

import com.ravel.common.api.ApiResponse;
import com.ravel.system.application.rbac.RbacApplicationService;
import com.ravel.system.application.rbac.query.*;
import com.ravel.system.infrastructure.persistence.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/system")
@PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN')")
public class RbacController {
    private final RbacApplicationService service;
    private final RbacQueryService queries;

    public RbacController(RbacApplicationService service, RbacQueryService queries) {
        this.service = service;
        this.queries = queries;
    }

    @GetMapping("/users")
    public ApiResponse<List<UserView>> users(HttpServletRequest request) {
        return ok(queries.listUsers(), request);
    }

    @PostMapping("/users")
    public ApiResponse<UserView> createUser(@Valid @RequestBody UserRequest body, HttpServletRequest request) {
        return ok(UserView.from(service.createUser(body.toCommand())), request);
    }

    @PutMapping("/users/{id}")
    public ApiResponse<UserView> updateUser(@PathVariable Long id, @Valid @RequestBody UserRequest body, HttpServletRequest request) {
        return ok(UserView.from(service.updateUser(id, body.toCommand())), request);
    }

    @DeleteMapping("/users/{id}")
    public ApiResponse<Void> deleteUser(@PathVariable Long id, HttpServletRequest request) {
        service.deleteUser(id);
        return ok(null, request);
    }

    @PutMapping("/users/{id}/roles")
    public ApiResponse<Void> assignUserRoles(@PathVariable Long id, @Valid @RequestBody IdList body, HttpServletRequest request) {
        service.assignUserRoles(id, body.ids());
        return ok(null, request);
    }

    @GetMapping("/users/{id}/roles")
    public ApiResponse<List<Long>> userRoleIds(@PathVariable Long id, HttpServletRequest request) {
        return ok(service.listUserRoleIds(id), request);
    }

    @GetMapping("/organizations")
    public ApiResponse<List<OrganizationView>> organizations(HttpServletRequest request) {
        return ok(queries.listOrganizations(), request);
    }

    @PostMapping("/organizations")
    public ApiResponse<OrganizationPO> createOrganization(@Valid @RequestBody OrganizationRequest body, HttpServletRequest request) {
        return ok(service.saveOrganization(new RbacApplicationService.OrganizationCommand(body.name(), body.parentId(), body.sortOrder())), request);
    }

    @DeleteMapping("/organizations/{id}")
    public ApiResponse<Void> deleteOrganization(@PathVariable Long id, HttpServletRequest request) {
        service.deleteOrganization(id);
        return ok(null, request);
    }

    @GetMapping("/roles")
    public ApiResponse<List<RoleView>> roles(HttpServletRequest request) {
        return ok(queries.listRoles(), request);
    }

    @PostMapping("/roles")
    public ApiResponse<RolePO> createRole(@Valid @RequestBody RoleRequest body, HttpServletRequest request) {
        return ok(service.saveRole(new RbacApplicationService.RoleCommand(body.code(), body.name(), body.description())), request);
    }

    @DeleteMapping("/roles/{id}")
    public ApiResponse<Void> deleteRole(@PathVariable Long id, HttpServletRequest request) {
        service.deleteRole(id);
        return ok(null, request);
    }

    @PutMapping("/roles/{id}/menus")
    public ApiResponse<Void> assignRoleMenus(@PathVariable Long id, @Valid @RequestBody IdList body, HttpServletRequest request) {
        service.assignRoleMenus(id, body.ids());
        return ok(null, request);
    }

    @GetMapping("/roles/{id}/menus")
    public ApiResponse<List<Long>> roleMenuIds(@PathVariable Long id, HttpServletRequest request) {
        return ok(service.listRoleMenuIds(id), request);
    }

    @GetMapping("/permissions")
    public ApiResponse<List<PermissionView>> permissions(HttpServletRequest request) {
        return ok(queries.listPermissions(), request);
    }

    @PostMapping("/permissions")
    public ApiResponse<PermissionPO> createPermission(@Valid @RequestBody PermissionRequest body,
                                                      HttpServletRequest request) {
        return ok(service.savePermission(new RbacApplicationService.PermissionCommand(
                body.permissionCode(), body.permissionType(), body.resourceCode(), body.actionCode(),
                body.rowPolicyMode(), body.rowPolicyExpression(), body.fieldName(), body.fieldMaskStrategy(),
                body.fieldMaskPrefix(), body.fieldMaskSuffix(), body.fieldMaskReplacement())), request);
    }

    @PutMapping("/roles/{id}/permissions")
    public ApiResponse<Void> assignRolePermissions(@PathVariable Long id, @Valid @RequestBody IdList body,
                                                   HttpServletRequest request) {
        service.assignRolePermissions(id, body.ids());
        return ok(null, request);
    }

    @GetMapping("/roles/{id}/permissions")
    public ApiResponse<List<Long>> rolePermissionIds(@PathVariable Long id, HttpServletRequest request) {
        return ok(service.listRolePermissionIds(id), request);
    }

    @GetMapping("/menus")
    public ApiResponse<List<MenuView>> menus(HttpServletRequest request) {
        return ok(queries.listMenus(), request);
    }

    @PostMapping("/menus")
    public ApiResponse<MenuPO> createMenu(@Valid @RequestBody MenuRequest body, HttpServletRequest request) {
        return ok(service.saveMenu(new RbacApplicationService.MenuCommand(body.parentId(), body.name(), body.path(), body.component(), body.permission(), body.menuType(), body.icon(), body.sortOrder(), body.visible())), request);
    }

    @PutMapping("/menus/{id}")
    public ApiResponse<MenuPO> updateMenu(@PathVariable Long id, @Valid @RequestBody MenuRequest body, HttpServletRequest request) {
        return ok(service.updateMenu(id, new RbacApplicationService.MenuCommand(body.parentId(), body.name(), body.path(), body.component(), body.permission(), body.menuType(), body.icon(), body.sortOrder(), body.visible())), request);
    }

    @DeleteMapping("/menus/{id}")
    public ApiResponse<Void> deleteMenu(@PathVariable Long id, HttpServletRequest request) {
        service.deleteMenu(id);
        return ok(null, request);
    }

    @GetMapping("/packages")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ApiResponse<List<ProductPackageView>> packages(HttpServletRequest request) {
        return ok(queries.listPackages(), request);
    }

    @PostMapping("/packages")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ApiResponse<ProductPackagePO> createPackage(@Valid @RequestBody PackageRequest body, HttpServletRequest request) {
        return ok(service.savePackage(new RbacApplicationService.ProductPackageCommand(body.code(), body.name(), body.description(), body.price(), body.currency(), body.quotaJson())), request);
    }

    @PutMapping("/tenant/package/{packageId}")
    public ApiResponse<TenantPackagePO> assignPackage(@PathVariable Long packageId, HttpServletRequest request) {
        return ok(service.assignPackage(packageId), request);
    }

    @GetMapping("/tenant/package")
    public ApiResponse<TenantPackageView> currentPackage(HttpServletRequest request) {
        return ok(queries.currentPackage(), request);
    }

    private <T> ApiResponse<T> ok(T value, HttpServletRequest request) {
        Object trace = request.getAttribute(com.ravel.common.web.TraceIdFilter.TRACE_ID_ATTRIBUTE);
        return ApiResponse.ok(value, trace == null ? null : trace.toString());
    }

    public record IdList(@NotNull List<Long> ids) {
    }

    public record UserRequest(@NotBlank @Size(max = 128) String username, String password,
                              @NotBlank @Size(max = 128) String displayName,
                              String email, String phone, String status, Long orgId) {
        RbacApplicationService.UserCommand toCommand() {
            return new RbacApplicationService.UserCommand(username, password == null ? "change-me-now" : password, displayName, email, phone, status, orgId);
        }
    }

    public record OrganizationRequest(@NotBlank @Size(max = 128) String name, Long parentId, Integer sortOrder) {
    }

    public record RoleRequest(@NotBlank @Size(max = 128) String code, @NotBlank @Size(max = 128) String name,
                              String description) {
    }

    public record MenuRequest(Long parentId, @NotBlank @Size(max = 128) String name, String path, String component,
                              String permission, String menuType, String icon, Integer sortOrder, Boolean visible) {
    }

    public record PermissionRequest(@NotBlank @Size(max = 256) String permissionCode,
                                    @NotBlank String permissionType,
                                    @NotBlank @Size(max = 256) String resourceCode,
                                    String actionCode, String rowPolicyMode, String rowPolicyExpression,
                                    String fieldName, String fieldMaskStrategy, Integer fieldMaskPrefix,
                                    Integer fieldMaskSuffix, String fieldMaskReplacement) {
    }

    public record PackageRequest(@NotBlank @Size(max = 128) String code, @NotBlank @Size(max = 128) String name,
                                 String description,
                                 @NotNull BigDecimal price, String currency, String quotaJson) {
    }

}
