package com.ravel.system.domain.apikey.port;

import com.ravel.system.domain.apikey.model.EncryptedApiSecret;
import com.ravel.system.domain.apikey.model.PlainApiSecret;

public interface ApiKeySecretProtector {
    EncryptedApiSecret encrypt(String plainSecret, String keyVersion);
    String decrypt(EncryptedApiSecret encryptedSecret);
    PlainApiSecret generatePlainSecret();
    String currentKeyVersion();
}
