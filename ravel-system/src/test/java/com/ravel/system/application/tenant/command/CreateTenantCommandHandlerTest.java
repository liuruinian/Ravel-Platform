package com.ravel.system.application.tenant.command;

import com.ravel.system.domain.tenant.Tenant;
import com.ravel.system.domain.tenant.TenantId;
import com.ravel.system.domain.tenant.TenantRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CreateTenantCommandHandlerTest {
    @Test
    void commandHandlerPersistsAggregateAndReturnsReadModel() {
        InMemoryTenantRepository repository = new InMemoryTenantRepository();
        CreateTenantCommandHandler handler = new CreateTenantCommandHandler(repository,
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

        var view = handler.handle(new CreateTenantCommand("acme", "Acme"));

        assertThat(view.id()).isEqualTo("acme");
        assertThat(view.status()).isEqualTo("ACTIVE");
        assertThat(repository.findById(new TenantId("acme"))).isPresent();
    }

    @Test
    void commandHandlerRejectsDuplicateAggregate() {
        InMemoryTenantRepository repository = new InMemoryTenantRepository();
        repository.save(Tenant.create(new TenantId("acme"), "Acme", Instant.now()));
        CreateTenantCommandHandler handler = new CreateTenantCommandHandler(repository);

        assertThatThrownBy(() -> handler.handle(new CreateTenantCommand("acme", "Another")))
                .hasMessage("Tenant already exists");
    }

    private static final class InMemoryTenantRepository implements TenantRepository {
        private final Map<String, Tenant> values = new HashMap<>();

        @Override
        public Optional<Tenant> findById(TenantId id) {
            return Optional.ofNullable(values.get(id.value()));
        }

        @Override
        public List<Tenant> findAll() {
            return List.copyOf(values.values());
        }

        @Override
        public void save(Tenant tenant) {
            values.put(tenant.id().value(), tenant);
        }
    }
}
