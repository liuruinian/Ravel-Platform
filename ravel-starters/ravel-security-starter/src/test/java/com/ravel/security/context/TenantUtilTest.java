package com.ravel.security.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TenantUtilTest {
    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void useRestoresPreviousContext() {
        TenantContext.setExecutionContext(new TenantExecutionContext("platform", "admin", true, false, "test"));

        String result = TenantUtil.use("acme", () -> {
            assertEquals("acme", TenantContext.requireTenantId());
            return TenantContext.requireExecutionContext().source();
        });

        assertEquals("explicit", result);
        assertEquals("platform", TenantContext.requireTenantId());
    }

    @Test
    void ignoreTenantFilterRequiresPlatformScope() {
        TenantContext.setExecutionContext(new TenantExecutionContext("acme", "user", false, false, "test"));
        assertThrows(TenantContextException.class, () -> TenantUtil.ignoreTenantFilter(() -> "unsafe"));
    }
}
