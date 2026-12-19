package com.ravel.system.domain.apikey.model;

/** Stable domain error translated at the HTTP boundary. */
public final class ApiKeyViolation extends IllegalArgumentException {
    private final String code;

    public ApiKeyViolation(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() { return code; }

    public static ApiKeyViolation missing() {
        return new ApiKeyViolation("API_KEY_NOT_FOUND", "API-Key not found in this tenant");
    }

    public static ApiKeyViolation conflict() {
        return new ApiKeyViolation("API_KEY_VERSION_CONFLICT", "API-Key version has changed, refresh and retry");
    }
}
