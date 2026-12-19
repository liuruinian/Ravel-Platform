package com.ravel.system.infrastructure.apikey.secret;

import com.ravel.system.domain.apikey.model.EncryptedApiSecret;
import com.ravel.system.domain.apikey.model.PlainApiSecret;
import com.ravel.system.domain.apikey.port.ApiKeySecretProtector;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

public final class AesGcmApiKeySecretProtector implements ApiKeySecretProtector {
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH = 128;
    private final byte[] key;
    private final String currentKeyVersion;
    private final SecureRandom secureRandom = new SecureRandom();

    public AesGcmApiKeySecretProtector(String base64Key, String currentKeyVersion) {
        this.key = Base64.getDecoder().decode(base64Key);
        if (key.length != 16 && key.length != 24 && key.length != 32) throw new IllegalArgumentException("AES key must be 128, 192 or 256 bits");
        if (currentKeyVersion == null || !currentKeyVersion.matches("[A-Za-z0-9_-]{1,32}")) throw new IllegalArgumentException("key version is required");
        this.currentKeyVersion = currentKeyVersion;
    }

    @Override public String currentKeyVersion() { return currentKeyVersion; }

    @Override
    public EncryptedApiSecret encrypt(String plainSecret, String keyVersion) {
        if (!currentKeyVersion.equals(keyVersion)) throw new IllegalArgumentException("Unknown key version");
        try {
            byte[] iv = new byte[IV_LENGTH];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG_LENGTH, iv));
            byte[] ciphertext = cipher.doFinal(plainSecret.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);
            return EncryptedApiSecret.of("AK:" + keyVersion + ":" + Base64.getUrlEncoder().withoutPadding().encodeToString(combined));
        } catch (Exception exception) {
            throw new IllegalStateException("Could not encrypt API secret", exception);
        }
    }

    @Override
    public String decrypt(EncryptedApiSecret encryptedSecret) {
        String[] parts = encryptedSecret.value().split(":", 3);
        if (parts.length != 3 || !"AK".equals(parts[0]) || !currentKeyVersion.equals(parts[1])) {
            throw new IllegalArgumentException("Unknown key version");
        }
        try {
            byte[] combined = Base64.getUrlDecoder().decode(parts[2]);
            if (combined.length <= IV_LENGTH) throw new IllegalArgumentException("Invalid encrypted API secret");
            byte[] iv = java.util.Arrays.copyOfRange(combined, 0, IV_LENGTH);
            byte[] ciphertext = java.util.Arrays.copyOfRange(combined, IV_LENGTH, combined.length);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG_LENGTH, iv));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalArgumentException("Could not decrypt API secret", exception);
        }
    }

    @Override
    public PlainApiSecret generatePlainSecret() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return new PlainApiSecret(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
    }
}
