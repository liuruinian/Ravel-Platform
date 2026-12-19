package com.ravel.system.application.tenant.command;

import com.ravel.common.exception.RavelException;
import com.ravel.system.application.tenant.TenantView;
import com.ravel.system.application.tenant.port.TenantEventPublisher;
import com.ravel.system.domain.tenant.Tenant;
import com.ravel.system.domain.tenant.TenantId;
import com.ravel.system.domain.tenant.TenantRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RenameTenantCommandHandler {
    private final TenantRepository tenantRepository;
    private final TenantEventPublisher eventPublisher;

    public RenameTenantCommandHandler(TenantRepository tenantRepository) {
        this(tenantRepository, events -> {
        });
    }

    @Autowired
    public RenameTenantCommandHandler(TenantRepository tenantRepository, TenantEventPublisher eventPublisher) {
        this.tenantRepository = tenantRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public TenantView handle(RenameTenantCommand command) {
        Tenant tenant = tenantRepository.findById(new TenantId(command.tenantId()))
                .orElseThrow(() -> new RavelException("TENANT_NOT_FOUND", "Tenant not found"));
        tenant.rename(command.name());
        tenantRepository.save(tenant);
        eventPublisher.append(tenant.pullDomainEvents());
        return TenantView.from(tenant);
    }
}
