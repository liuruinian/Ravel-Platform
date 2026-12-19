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

/**
 * Command handler in the application layer.
 */
@Service
public class CreateTenantCommandHandler {
    private final TenantRepository tenantRepository;
    private final Clock clock;
    private final TenantEventPublisher eventPublisher;

    public CreateTenantCommandHandler(TenantRepository tenantRepository) {
        this(tenantRepository, Clock.systemUTC(), events -> {
        });
    }

    CreateTenantCommandHandler(TenantRepository tenantRepository, Clock clock) {
        this(tenantRepository, clock, events -> {
        });
    }

    @Autowired
    public CreateTenantCommandHandler(TenantRepository tenantRepository, Clock clock,
                                      TenantEventPublisher eventPublisher) {
        this.tenantRepository = tenantRepository;
        this.clock = clock;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public TenantView handle(CreateTenantCommand command) {
        TenantId tenantId = new TenantId(command.tenantId());
        if (tenantRepository.findById(tenantId).isPresent()) {
            throw new RavelException("TENANT_ALREADY_EXISTS", "Tenant already exists");
        }
        Tenant tenant = Tenant.create(tenantId, command.name(),
                command.isolationMode() == null ? com.ravel.system.domain.tenant.TenantIsolationMode.SHARED_SCHEMA
                        : command.isolationMode(), Instant.now(clock));
        tenantRepository.save(tenant);
        eventPublisher.append(tenant.pullDomainEvents());
        return TenantView.from(tenant);
    }
}
