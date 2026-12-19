package com.ravel.system.domain.iam;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RowPermissionDslCompilerTest {
    private final Set<String> columns = Set.of("status", "org_id", "owner_id");

    @Test
    void compilesFixedDslToBoundParameters() {
        SqlPredicate predicate = new RowPermissionDslCompiler(columns)
                .compile("status == 'ACTIVE' AND org_id IN (:orgId, 2)", Map.of("orgId", 7L));

        assertEquals("(status = :p0 AND org_id IN (:p1, :p2))", predicate.sql());
        assertEquals("ACTIVE", predicate.parameters().get("p0"));
        assertEquals(7L, predicate.parameters().get("p1"));
        assertEquals(2L, predicate.parameters().get("p2"));
    }

    @Test
    void rejectsColumnsOutsideAllowlist() {
        assertThrows(IllegalArgumentException.class, () -> new RowPermissionDslCompiler(columns)
                .compile("password == 'secret'", Map.of()));
    }
}
