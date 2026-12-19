package com.ravel.system.domain.apikey.model;

import java.util.Objects;

public record EncryptedApiSecret(String value) {
    public EncryptedApiSecret {
        Objects.requireNonNull(value, "encryptedSecret");
        if (!value.startsWith("AK:")) throw new IllegalArgumentException("Encrypted API secret must start with AK:");
    }

    public static EncryptedApiSecret of(String value) { return new EncryptedApiSecret(value); }
    @Override public String toString() { return "[REDACTED]"; }
}
