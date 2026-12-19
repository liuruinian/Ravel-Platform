package com.ravel.security.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TenantContextTest {

    @AfterEach
    void clearContext() {
        TenantContext.clear();
    }

    @Test
    void withTenantRestoresPreviousContext() {
        TenantContext.setTenantId("outer");
        String result = TenantContext.withTenant("acme", () -> {
            assertEquals("acme", TenantContext.requireTenantId());
            return "ok";
        });

        assertEquals("ok", result);
        assertEquals("outer", TenantContext.requireTenantId());
    }

    @Test
    void wrapPropagatesTenantAndRestoresWorkerContext() {
        TenantContext.setTenantId("acme");
        final String[] observed = new String[1];
        Runnable wrapped = TenantContext.wrap(() -> observed[0] = TenantContext.getTenantId());
        TenantContext.clear();

        wrapped.run();

        assertEquals("acme", observed[0]);
        assertNull(TenantContext.getTenantId());
    }

    @Test
    void requireTenantFailsWhenContextIsEmpty() {
        assertThrows(TenantNotResolvedException.class, TenantContext::requireTenantId);
    }
}
