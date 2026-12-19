package com.ravel.system.application.tenant.command;

import com.ravel.common.exception.RavelException;
import com.ravel.system.application.tenant.TenantView;
import com.ravel.system.application.tenant.port.TenantEventPublisher;
import com.ravel.system.domain.tenant.Tenant;
import com.ravel.system.domain.tenant.TenantDeletionPolicy;
import com.ravel.system.domain.tenant.TenantId;
import com.ravel.system.domain.tenant.TenantRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class DeleteTenantCommandHandler {
    private final TenantRepository tenantRepository;
    private final Clock clock;
    private final TenantDeletionPolicy policy;
    private final TenantEventPublisher eventPublisher;

    @Autowired
    public DeleteTenantCommandHandler(TenantRepository tenantRepository,
                                      @Value("${ravel.tenant.retention-days:30}") int retentionDays,
                                      TenantEventPublisher eventPublisher) {
        this(tenantRepository, Clock.systemUTC(), new TenantDeletionPolicy(Duration.ofDays(retentionDays)), eventPublisher);
    }

    DeleteTenantCommandHandler(TenantRepository tenantRepository, Clock clock, TenantDeletionPolicy policy) {
        this(tenantRepository, clock, policy, events -> {
        });
    }

    DeleteTenantCommandHandler(TenantRepository tenantRepository, Clock clock, TenantDeletionPolicy policy,
                               TenantEventPublisher eventPublisher) {
        this.tenantRepository = tenantRepository;
        this.clock = clock;
        this.policy = policy;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public TenantView handle(DeleteTenantCommand command) {
        Tenant tenant = tenantRepository.findById(new TenantId(command.tenantId()))
                .orElseThrow(() -> new RavelException("TENANT_NOT_FOUND", "Tenant not found"));
        tenant.softDelete(Instant.now(clock), policy);
        tenantRepository.save(tenant);
        eventPublisher.append(tenant.pullDomainEvents());
        return TenantView.from(tenant);
    }
}
