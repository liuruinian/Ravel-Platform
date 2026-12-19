package com.ravel.system.domain.apikey.model;

import java.util.Objects;

public record PlainApiSecret(String value) {
    public PlainApiSecret {
        Objects.requireNonNull(value, "plainSecret");
        if (value.isBlank()) throw new IllegalArgumentException("Plain API secret cannot be blank");
    }
    @Override public String toString() { return "[REDACTED]"; }
}
