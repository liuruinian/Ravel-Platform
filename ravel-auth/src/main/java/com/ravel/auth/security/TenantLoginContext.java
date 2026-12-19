package com.ravel.auth.security;

public final class TenantLoginContext {
    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private TenantLoginContext() {
    }

    public static void set(String tenantId) {
        CURRENT.set(tenantId);
    }

    public static String get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
