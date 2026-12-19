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

import java.time.Clock;
import java.time.Instant;

@Service
public class ActivateTenantCommandHandler {
    private final TenantRepository tenantRepository;
    private final Clock clock;
    private final TenantEventPublisher eventPublisher;

    public ActivateTenantCommandHandler(TenantRepository tenantRepository) {
        this(tenantRepository, Clock.systemUTC(), events -> {
        });
    }

    @Autowired
    public ActivateTenantCommandHandler(TenantRepository tenantRepository, Clock clock,
                                        TenantEventPublisher eventPublisher) {
        this.tenantRepository = tenantRepository;
        this.clock = clock;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public TenantView handle(ActivateTenantCommand command) {
        Tenant tenant = tenantRepository.findById(new TenantId(command.tenantId()))
                .orElseThrow(() -> new RavelException("TENANT_NOT_FOUND", "Tenant not found"));
        tenant.activate(Instant.now(clock));
        tenantRepository.save(tenant);
        eventPublisher.append(tenant.pullDomainEvents());
        return TenantView.from(tenant);
    }
}
