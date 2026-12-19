package com.ravel.system.domain.iam;

import java.util.Locale;
import java.util.Objects;

/**
 * Row permissions accept a fixed DSL for portable rules and a restricted SQL
 * predicate for advanced read-only cases. The infrastructure layer still binds
 * tenant_id independently and never trusts this expression as a tenant guard.
 */
public record RowPermissionPolicy(Mode mode, String expression) {
    public RowPermissionPolicy {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(expression, "expression");
        if (expression.isBlank() || expression.length() > 4000) {
            throw new IllegalArgumentException("Permission expression is invalid");
        }
        if (mode == Mode.SQL) {
            validateSqlPredicate(expression);
        }
    }

    private static void validateSqlPredicate(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);
        if (normalized.contains(";") || normalized.contains("--") || normalized.contains("/*")
                || normalized.matches(".*\\b(select|union|from|join|insert|update|delete|drop|alter|truncate|create|grant|revoke|copy|execute|call|into)\\b.*")) {
            throw new IllegalArgumentException("SQL permission must be a single read-only predicate");
        }
    }

    public enum Mode {
        DSL,
        SQL
    }
}
