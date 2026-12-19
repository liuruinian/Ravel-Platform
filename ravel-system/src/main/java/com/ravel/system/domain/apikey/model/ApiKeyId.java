package com.ravel.system.domain.apikey.model;

public record ApiKeyId(long value) {
    public ApiKeyId {
        if (value < 0) throw new IllegalArgumentException("API-Key id cannot be negative");
    }
}
