package com.ravel.system.infrastructure.apikey.config;

import com.ravel.common.exception.RavelException;
import com.ravel.system.domain.apikey.model.EncryptedApiSecret;
import com.ravel.system.domain.apikey.model.PlainApiSecret;
import com.ravel.system.domain.apikey.port.ApiKeySecretProtector;
import com.ravel.system.infrastructure.apikey.secret.AesGcmApiKeySecretProtector;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApiKeyInfrastructureConfiguration {
    @Bean
    @ConditionalOnMissingBean(ApiKeySecretProtector.class)
    ApiKeySecretProtector apiKeySecretProtector(
            @Value("${ravel.apisix.api-key.kek:}") String kek,
            @Value("${ravel.apisix.api-key.kek-version:v1}") String keyVersion) {
        if (kek == null || kek.isBlank()) return new UnavailableApiKeySecretProtector(keyVersion);
        return new AesGcmApiKeySecretProtector(kek, keyVersion);
    }

    private static final class UnavailableApiKeySecretProtector implements ApiKeySecretProtector {
        private final String version;
        private UnavailableApiKeySecretProtector(String version) { this.version = version; }
        @Override public EncryptedApiSecret encrypt(String plainSecret, String keyVersion) { throw unavailable(); }
        @Override public String decrypt(EncryptedApiSecret encryptedSecret) { throw unavailable(); }
        @Override public PlainApiSecret generatePlainSecret() { throw unavailable(); }
        @Override public String currentKeyVersion() { return version; }
        private RavelException unavailable() { return new RavelException("API_KEY_SECRET_NOT_CONFIGURED", "RAVEL_API_KEY_KEK is not configured"); }
    }
}
