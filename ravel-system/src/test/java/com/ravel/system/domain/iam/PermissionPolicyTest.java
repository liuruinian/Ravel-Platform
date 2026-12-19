package com.ravel.system.domain.iam;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class PermissionPolicyTest {
    @Test
    void sqlPolicyRejectsStatementsAndComments() {
        assertThrows(IllegalArgumentException.class,
                () -> new RowPermissionPolicy(RowPermissionPolicy.Mode.SQL, "tenant_id = :tenantId; delete from ravel_user"));
        assertThrows(IllegalArgumentException.class,
                () -> new RowPermissionPolicy(RowPermissionPolicy.Mode.SQL, "status = 'ACTIVE' -- bypass"));
        assertThrows(IllegalArgumentException.class,
                () -> new RowPermissionPolicy(RowPermissionPolicy.Mode.SQL, "select secret from ravel_user"));
    }

    @Test
    void fieldGrantRequiresMaskPolicy() {
        assertThrows(IllegalArgumentException.class, () -> new PermissionGrant(
                "tenant-a", "user.email", PermissionType.FIELD, "user", "read", null, null));
    }
}
