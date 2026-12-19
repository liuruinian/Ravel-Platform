package com.ravel.system.domain.apikey.model;

import java.util.Objects;

public record UserBinding(long userId, String tenantId) {
    public UserBinding {
        if (userId <= 0) throw new IllegalArgumentException("userId must be positive");
        Objects.requireNonNull(tenantId, "tenantId");
        if (tenantId.isBlank()) throw new IllegalArgumentException("tenantId cannot be blank");
    }
    public static UserBinding of(long userId, String tenantId) { return new UserBinding(userId, tenantId); }
}
