package com.ravel.security.context;

public class TenantContextException extends RuntimeException {
    public TenantContextException(String message) {
        super(message);
    }
}
