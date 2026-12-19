package com.ravel.system.domain.iam;

import java.util.Objects;

public record FieldMaskPolicy(String fieldName, FieldMaskStrategy strategy, Integer visiblePrefix,
                              Integer visibleSuffix, String replacement) {
    public FieldMaskPolicy {
        Objects.requireNonNull(fieldName, "fieldName");
        Objects.requireNonNull(strategy, "strategy");
        if (fieldName.isBlank()) {
            throw new IllegalArgumentException("Field name is required");
        }
        if (visiblePrefix != null && visiblePrefix < 0) {
            throw new IllegalArgumentException("visiblePrefix cannot be negative");
        }
        if (visibleSuffix != null && visibleSuffix < 0) {
            throw new IllegalArgumentException("visibleSuffix cannot be negative");
        }
    }
}
