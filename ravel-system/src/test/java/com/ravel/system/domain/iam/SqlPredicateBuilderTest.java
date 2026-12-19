package com.ravel.system.domain.iam;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SqlPredicateBuilderTest {
    @Test
    void alwaysAddsTenantPredicateAndBindsSqlParameters() {
        SqlPredicate predicate = SqlPredicateBuilder.build("u", "acme",
                new RowPermissionPolicy(RowPermissionPolicy.Mode.SQL, "u.status = :status"),
                Set.of("u.status", "status"), Map.of("status", "ACTIVE"));

        assertEquals("(u.tenant_id = :tenantId) AND (u.status = :status)", predicate.sql());
        assertEquals("acme", predicate.parameters().get("tenantId"));
        assertEquals("ACTIVE", predicate.parameters().get("status"));
    }

    @Test
    void rejectsUnallowlistedSqlIdentifiers() {
        assertThrows(IllegalArgumentException.class, () -> SqlPredicateBuilder.build("u", "acme",
                new RowPermissionPolicy(RowPermissionPolicy.Mode.SQL, "u.secret = :value"),
                Set.of("u.status"), Map.of("value", "x")));
    }
}
