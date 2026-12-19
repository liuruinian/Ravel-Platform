package com.ravel.system.domain.tenant;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Value object for the tenant aggregate identifier.
 */
public record TenantId(String value) {
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{0,63}");

    public TenantId {
        Objects.requireNonNull(value, "tenantId");
        value = value.trim();
        if (!SAFE_ID.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid tenant identifier");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
