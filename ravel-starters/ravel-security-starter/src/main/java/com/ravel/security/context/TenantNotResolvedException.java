package com.ravel.security.context;

/**
 * Raised when application code requires a tenant outside a tenant request.
 */
public class TenantNotResolvedException extends IllegalStateException {
    public TenantNotResolvedException(String message) {
        super(message);
    }
}
