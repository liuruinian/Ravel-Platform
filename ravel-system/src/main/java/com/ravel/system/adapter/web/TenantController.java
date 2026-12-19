package com.ravel.system.adapter.web;

import com.ravel.common.api.ApiResponse;
import com.ravel.security.context.TenantContext;
import com.ravel.system.application.tenant.TenantView;
import com.ravel.system.application.tenant.command.*;
import com.ravel.system.application.tenant.query.GetCurrentTenantQuery;
import com.ravel.system.application.tenant.query.GetCurrentTenantQueryHandler;
import com.ravel.system.application.tenant.query.ListTenantsQuery;
import com.ravel.system.application.tenant.query.ListTenantsQueryHandler;
import com.ravel.system.domain.tenant.TenantIsolationMode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/system")
public class TenantController {
    private final CreateTenantCommandHandler createTenant;
    private final GetCurrentTenantQueryHandler getCurrentTenant;
    private final ListTenantsQueryHandler listTenants;
    private final RenameTenantCommandHandler renameTenant;
    private final SuspendTenantCommandHandler suspendTenant;
    private final ActivateTenantCommandHandler activateTenant;
    private final DeleteTenantCommandHandler deleteTenant;

    public TenantController(CreateTenantCommandHandler createTenant,
                            GetCurrentTenantQueryHandler getCurrentTenant,
                            ListTenantsQueryHandler listTenants,
                            RenameTenantCommandHandler renameTenant,
                            SuspendTenantCommandHandler suspendTenant,
                            ActivateTenantCommandHandler activateTenant,
                            DeleteTenantCommandHandler deleteTenant) {
        this.createTenant = createTenant;
        this.getCurrentTenant = getCurrentTenant;
        this.listTenants = listTenants;
        this.renameTenant = renameTenant;
        this.suspendTenant = suspendTenant;
        this.activateTenant = activateTenant;
        this.deleteTenant = deleteTenant;
    }

    @PostMapping("/tenants")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ApiResponse<TenantView> create(@Valid @RequestBody CreateTenantRequest request,
                                          HttpServletRequest httpRequest) {
        TenantView view = createTenant.handle(new CreateTenantCommand(request.tenantId(), request.name(), request.isolationMode()));
        return ApiResponse.ok(view, traceId(httpRequest));
    }

    @GetMapping("/tenant/me")
    public ApiResponse<TenantView> current(HttpServletRequest httpRequest) {
        String tenantId = TenantContext.requireTenantId();
        TenantView view = getCurrentTenant.handle(new GetCurrentTenantQuery(tenantId));
        return ApiResponse.ok(view, traceId(httpRequest));
    }

    @GetMapping("/tenants")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ApiResponse<List<TenantView>> list(HttpServletRequest httpRequest) {
        return ApiResponse.ok(listTenants.handle(new ListTenantsQuery()), traceId(httpRequest));
    }

    @PutMapping("/tenants/{tenantId}")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ApiResponse<TenantView> rename(@PathVariable String tenantId,
                                          @Valid @RequestBody RenameTenantRequest request,
                                          HttpServletRequest httpRequest) {
        return ApiResponse.ok(renameTenant.handle(new RenameTenantCommand(tenantId, request.name())), traceId(httpRequest));
    }

    @PostMapping("/tenants/{tenantId}/suspend")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ApiResponse<TenantView> suspend(@PathVariable String tenantId, HttpServletRequest httpRequest) {
        return ApiResponse.ok(suspendTenant.handle(new SuspendTenantCommand(tenantId)), traceId(httpRequest));
    }

    @PostMapping("/tenants/{tenantId}/activate")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ApiResponse<TenantView> activate(@PathVariable String tenantId, HttpServletRequest httpRequest) {
        return ApiResponse.ok(activateTenant.handle(new ActivateTenantCommand(tenantId)), traceId(httpRequest));
    }

    @DeleteMapping("/tenants/{tenantId}")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ApiResponse<TenantView> delete(@PathVariable String tenantId, HttpServletRequest httpRequest) {
        return ApiResponse.ok(deleteTenant.handle(new DeleteTenantCommand(tenantId)), traceId(httpRequest));
    }

    private String traceId(HttpServletRequest request) {
        Object value = request.getAttribute(com.ravel.common.web.TraceIdFilter.TRACE_ID_ATTRIBUTE);
        return value == null ? null : value.toString();
    }

    public record CreateTenantRequest(@NotBlank @Size(max = 64) String tenantId,
                                      @NotBlank @Size(max = 128) String name,
                                      TenantIsolationMode isolationMode) {
    }

    public record RenameTenantRequest(@NotBlank @Size(max = 128) String name) {
    }
}
