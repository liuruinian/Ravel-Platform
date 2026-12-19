package com.ravel.system.application.apikey;

import com.ravel.security.context.TenantContext;
import com.ravel.system.application.apikey.command.BindApiKeyUserCommand;
import com.ravel.system.application.apikey.command.CreateApiKeyCommand;
import com.ravel.system.application.apikey.port.ApiKeyEventPublisher;
import com.ravel.system.application.apikey.query.ApiKeyQueryRepository;
import com.ravel.system.application.apikey.view.ApiKeyView;
import com.ravel.system.domain.apikey.model.*;
import com.ravel.system.domain.apikey.port.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import java.time.Clock;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApiKeyApplicationServiceTest {
    private final ApiKeyRepository repository = mock(ApiKeyRepository.class);
    private final ApiKeySecretProtector secrets = mock(ApiKeySecretProtector.class);
    private final ApiKeyOwnershipPolicy ownership = mock(ApiKeyOwnershipPolicy.class);
    private final ApiKeyEventPublisher events = mock(ApiKeyEventPublisher.class);
    private final ApiKeyQueryRepository queries = mock(ApiKeyQueryRepository.class);
    private final ApiKeyApplicationService service = new ApiKeyApplicationService(
            repository, secrets, ownership, events, queries, Clock.systemUTC());

    @AfterEach void clearTenant() { TenantContext.clear(); }

    @Test void createWritesAggregateAndOutboxButReturnsSecretOnlyOnce() {
        TenantContext.setTenantId("demo");
        when(repository.nextId()).thenReturn(1L);
        when(secrets.currentKeyVersion()).thenReturn("v1");
        when(secrets.generatePlainSecret()).thenReturn(new PlainApiSecret("plain-secret"));
        when(secrets.encrypt("plain-secret", "v1")).thenReturn(EncryptedApiSecret.of("AK:v1:ciphertext"));
        ApiKeyView result = mock(ApiKeyView.class);
        when(result.secretConfigured()).thenReturn(true);
        when(queries.find(any())).thenReturn(result);
        var view = service.create(new CreateApiKeyCommand("demo", "acme", "Acme", "acme-app", "admin"));

        assertThat(view.plainSecret()).isEqualTo("plain-secret");
        assertThat(view.secretVisibleOnce()).isTrue();
        assertThat(view.apiKey().secretConfigured()).isTrue();
        verify(repository).insert(any(ApiKeyBinding.class), eq("admin"));
        verify(events).append(argThat(list -> list.size() == 1 && list.getFirst().aggregateId().equals("1")), eq("admin"));
        assertThat(view.toString()).doesNotContain("AK:v1:ciphertext", "plain-secret");
    }

    @Test void bindRejectsAnotherTenantBeforeLoadingTheRecord() {
        TenantContext.setTenantId("demo");
        assertThatThrownBy(() -> service.bind(new BindApiKeyUserCommand("other", 1, 9, 0, "admin")))
                .isInstanceOf(ApiKeyViolation.class).hasMessageContaining("tenant");
        verifyNoInteractions(events, repository, ownership);
    }
}
