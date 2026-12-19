package com.ravel.system.domain.apikey;

import com.ravel.system.domain.apikey.model.EncryptedApiSecret;
import com.ravel.system.infrastructure.apikey.secret.AesGcmApiKeySecretProtector;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApiKeySecretProtectorTest {
    private static final String KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    @Test
    void encryptsAndDecryptsWithVersionedAesGcmCiphertext() {
        AesGcmApiKeySecretProtector protector = new AesGcmApiKeySecretProtector(KEY, "v1");

        EncryptedApiSecret encrypted = protector.encrypt("plain-secret", "v1");

        assertThat(encrypted.value()).startsWith("AK:v1:");
        assertThat(protector.decrypt(encrypted)).isEqualTo("plain-secret");
    }

    @Test
    void rejectsUnknownKeyVersion() {
        AesGcmApiKeySecretProtector protector = new AesGcmApiKeySecretProtector(KEY, "v1");

        assertThatThrownBy(() -> protector.decrypt(EncryptedApiSecret.of("AK:v2:unknown")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("key version");
    }
}
