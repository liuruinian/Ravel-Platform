package com.ravel.system.application.tenant.command;

import com.ravel.system.domain.tenant.TenantIsolationMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTenantCommand(
        @NotBlank @Size(max = 64) String tenantId,
        @NotBlank @Size(max = 128) String name,
        TenantIsolationMode isolationMode) {

    public CreateTenantCommand(String tenantId, String name) {
        this(tenantId, name, TenantIsolationMode.SHARED_SCHEMA);
    }
}
