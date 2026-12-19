package com.ravel.system.domain.subscription;

import java.util.Objects;

public record QuotaPolicy(String code, long limit) {
    public QuotaPolicy {
        Objects.requireNonNull(code, "code");
        if (code.isBlank() || limit < 0) {
            throw new IllegalArgumentException("Quota code and limit are invalid");
        }
    }
}
