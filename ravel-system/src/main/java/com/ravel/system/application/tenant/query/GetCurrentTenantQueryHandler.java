package com.ravel.system.application.tenant.query;

import com.ravel.common.exception.RavelException;
import com.ravel.system.application.tenant.TenantView;
import com.ravel.system.domain.tenant.Tenant;
import com.ravel.system.domain.tenant.TenantId;
import com.ravel.system.domain.tenant.TenantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Query handler. It returns a read model and does not expose persistence objects.
 */
@Service
public class GetCurrentTenantQueryHandler {
    private final TenantRepository tenantRepository;

    public GetCurrentTenantQueryHandler(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public TenantView handle(GetCurrentTenantQuery query) {
        Tenant tenant = tenantRepository.findById(new TenantId(query.tenantId()))
                .orElseThrow(() -> new RavelException("TENANT_NOT_FOUND", "Tenant is not registered"));
        return TenantView.from(tenant);
    }
}
