package com.ravel.security.context;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Explicit tenant scope helper for jobs, message consumers and platform-only
 * operations. Every scope is restored in a finally block.
 */
public final class TenantUtil {
    private TenantUtil() {
    }

    public static <T> T use(String tenantId, Supplier<T> action) {
        Objects.requireNonNull(action, "action");
        TenantExecutionContext previous = TenantContext.getExecutionContext();
        try {
            TenantContext.setExecutionContext(new TenantExecutionContext(
                    tenantId, previous == null ? null : previous.actorId(),
                    previous != null && previous.platformScope(), false, "explicit"));
            return action.get();
        } finally {
            TenantContext.restore(previous);
        }
    }

    public static void use(String tenantId, Runnable action) {
        use(tenantId, () -> {
            action.run();
            return null;
        });
    }

    public static <T> T ignoreTenantFilter(Supplier<T> action) {
        Objects.requireNonNull(action, "action");
        TenantExecutionContext current = TenantContext.requireExecutionContext();
        if (!current.platformScope()) {
            throw new TenantContextException("Only platform scope can ignore tenant filtering");
        }
        try {
            TenantContext.setExecutionContext(current.ignoreFilter());
            return action.get();
        } finally {
            TenantContext.restore(current);
        }
    }
}
