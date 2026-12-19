package com.ravel.system.domain.apikey;

import com.ravel.system.domain.apikey.event.ApiKeyBound;
import com.ravel.system.domain.apikey.event.ApiKeySecretRotated;
import com.ravel.system.domain.apikey.model.ApiKeyBinding;
import com.ravel.system.domain.apikey.model.ApiKeyCreationData;
import com.ravel.system.domain.apikey.model.ApiKeyLifecycleStatus;
import com.ravel.system.domain.apikey.model.AppKey;
import com.ravel.system.domain.apikey.model.CustomerIdentity;
import com.ravel.system.domain.apikey.model.EncryptedApiSecret;
import com.ravel.system.domain.apikey.model.OwnershipDecision;
import com.ravel.system.domain.apikey.model.UserBinding;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApiKeyBindingTest {
    private static final Instant NOW = Instant.parse("2026-12-19T00:00:00Z");
    private static final EncryptedApiSecret SECRET = EncryptedApiSecret.of("AK:v1:ciphertext");

    @Test
    void createsEnabledUnboundAggregateAndEmitsCreatedEvent() {
        ApiKeyBinding binding = ApiKeyBinding.create(
                ApiKeyCreationData.builder()
                        .tenantId("demo")
                        .customer(CustomerIdentity.builder().customerCode("acme").customerName("Acme").enabled(true).build())
                        .appKey(AppKey.of("acme-app"))
                        .encryptedSecret(SECRET)
                        .operator("admin")
                        .build(), NOW);

        assertThat(binding.status()).isEqualTo(ApiKeyLifecycleStatus.ENABLED);
        assertThat(binding.isBound()).isFalse();
        assertThat(binding.pullDomainEvents()).anyMatch(event -> event.eventType().equals("ApiKeyCreated"));
    }

    @Test
    void bindsOnlySameTenantActiveUserAndEmitsBoundEvent() {
        ApiKeyBinding binding = aggregate();

        binding.bindToUser(UserBinding.of(9L, "demo"), OwnershipDecision.allow(), NOW);

        assertThat(binding.userId()).isEqualTo(9L);
        assertThat(binding.pullDomainEvents()).anyMatch(event -> event instanceof ApiKeyBound);
        assertThatThrownBy(() -> binding.bindToUser(UserBinding.of(10L, "other"), OwnershipDecision.allow(), NOW))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("tenant");
    }

    @Test
    void rejectsDisabledCustomerAndInvalidOwnershipDecision() {
        ApiKeyBinding binding = ApiKeyBinding.create(
                ApiKeyCreationData.builder()
                        .tenantId("demo")
                        .customer(CustomerIdentity.builder().customerCode("acme").customerName("Acme").enabled(false).build())
                        .appKey(AppKey.of("acme-app-disabled"))
                        .encryptedSecret(SECRET)
                        .operator("admin")
                        .build(), NOW);

        assertThatThrownBy(() -> binding.bindToUser(UserBinding.of(9L, "demo"), OwnershipDecision.allow(), NOW))
                .isInstanceOf(com.ravel.system.domain.apikey.model.ApiKeyViolation.class)
                .hasMessageContaining("Customer is disabled");
        ApiKeyBinding active = aggregate();
        assertThatThrownBy(() -> active.bindToUser(UserBinding.of(9L, "demo"), OwnershipDecision.deny("user inactive"), NOW))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("user inactive");
        assertThat(binding.effectiveAccess(true, true)).isFalse();
    }

    @Test
    void rotatesSecretAndSoftDeleteRequiresUnbind() {
        ApiKeyBinding binding = aggregate();
        binding.bindToUser(UserBinding.of(9L, "demo"), OwnershipDecision.allow(), NOW);

        assertThatThrownBy(() -> binding.softDelete(NOW)).isInstanceOf(com.ravel.system.domain.apikey.model.ApiKeyViolation.class);
        binding.unbind("admin", NOW);
        binding.rotateSecret(EncryptedApiSecret.of("AK:v2:new-ciphertext"), NOW);
        assertThat(binding.secret().value()).startsWith("AK:v2:");
        assertThat(binding.pullDomainEvents()).anyMatch(event -> event instanceof ApiKeySecretRotated);
        binding.softDelete(NOW);
        assertThat(binding.status()).isEqualTo(ApiKeyLifecycleStatus.DELETED);
        assertThat(binding.effectiveAccess(true, true)).isFalse();
    }

    @Test
    void appKeyRejectsUnsafeCharacters() {
        assertThatThrownBy(() -> AppKey.of("../consumer")).isInstanceOf(IllegalArgumentException.class);
    }

    private ApiKeyBinding aggregate() {
        return ApiKeyBinding.create(ApiKeyCreationData.builder()
                .tenantId("demo")
                .customer(CustomerIdentity.builder().customerCode("acme").customerName("Acme").enabled(true).build())
                .appKey(AppKey.of("acme-app"))
                .encryptedSecret(SECRET)
                .operator("admin")
                .build(), NOW);
    }
}
