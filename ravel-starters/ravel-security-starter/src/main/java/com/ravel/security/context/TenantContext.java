package com.ravel.security.context;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Request-scoped tenant identity backed by a {@link ThreadLocal}.
 *
 * <p>Servlet filters must clear this context in a {@code finally} block. The
 * starter's {@code TenantFilter} does that automatically. Code that starts a
 * child task should explicitly propagate the tenant using {@link #wrap} or a
 * task decorator because servlet thread locals are not inherited.</p>
 */
public final class TenantContext {

    /**
     * The key used by JWT claims and audit records.
     */
    public static final String TENANT_CLAIM = "tenant_id";

    private static final ThreadLocal<String> CURRENT_TENANT = new ThreadLocal<>();
    private static final ThreadLocal<TenantExecutionContext> CURRENT_CONTEXT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static String getTenantId() {
        return CURRENT_TENANT.get();
    }

    public static void setTenantId(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalArgumentException("tenantId must not be blank");
        }
        CURRENT_TENANT.set(tenantId);
        TenantExecutionContext previous = CURRENT_CONTEXT.get();
        CURRENT_CONTEXT.set(new TenantExecutionContext(tenantId,
                previous == null ? null : previous.actorId(),
                previous != null && previous.platformScope(),
                previous != null && previous.tenantFilterIgnored(),
                previous == null ? "request" : previous.source()));
    }

    public static String requireTenantId() {
        String tenantId = getTenantId();
        if (tenantId == null || tenantId.isBlank()) {
            throw new TenantNotResolvedException("No tenant is bound to the current request");
        }
        return tenantId;
    }

    public static void clear() {
        CURRENT_TENANT.remove();
        CURRENT_CONTEXT.remove();
    }

    public static TenantExecutionContext getExecutionContext() {
        return CURRENT_CONTEXT.get();
    }

    public static void setExecutionContext(TenantExecutionContext context) {
        if (context == null) {
            clear();
            return;
        }
        CURRENT_CONTEXT.set(context);
        CURRENT_TENANT.set(context.tenantId());
    }

    public static TenantExecutionContext requireExecutionContext() {
        TenantExecutionContext context = CURRENT_CONTEXT.get();
        if (context == null) {
            throw new TenantNotResolvedException("No tenant execution context is bound");
        }
        return context;
    }

    static void restore(TenantExecutionContext context) {
        setExecutionContext(context);
    }

    /**
     * Runs code with a tenant bound and restores the previous value afterwards.
     * This is useful for scheduled jobs and message consumers.
     */
    public static <T> T withTenant(String tenantId, Supplier<T> action) {
        Objects.requireNonNull(action, "action");
        String previous = CURRENT_TENANT.get();
        TenantExecutionContext previousContext = CURRENT_CONTEXT.get();
        setTenantId(tenantId);
        try {
            return action.get();
        } finally {
            if (previous == null) {
                CURRENT_TENANT.remove();
            } else {
                CURRENT_TENANT.set(previous);
            }
            restore(previousContext);
        }
    }

    public static void withTenant(String tenantId, Runnable action) {
        Objects.requireNonNull(action, "action");
        withTenant(tenantId, () -> {
            action.run();
            return null;
        });
    }

    /**
     * Returns a runnable that restores the tenant captured at wrapping time.
     */
    public static Runnable wrap(Runnable action) {
        Objects.requireNonNull(action, "action");
        String captured = CURRENT_TENANT.get();
        TenantExecutionContext capturedContext = CURRENT_CONTEXT.get();
        return () -> {
            String previous = CURRENT_TENANT.get();
            TenantExecutionContext previousContext = CURRENT_CONTEXT.get();
            try {
                if (captured == null) {
                    CURRENT_TENANT.remove();
                } else {
                    CURRENT_TENANT.set(captured);
                }
                restore(capturedContext);
                action.run();
            } finally {
                if (previous == null) {
                    CURRENT_TENANT.remove();
                } else {
                    CURRENT_TENANT.set(previous);
                }
                restore(previousContext);
            }
        };
    }
}
