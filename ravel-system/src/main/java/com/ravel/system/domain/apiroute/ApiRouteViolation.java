package com.ravel.system.domain.apiroute;

/** Messages are safe for clients. Never include the remote document, address, credential, or HTTP response. */
public final class ApiRouteViolation extends IllegalArgumentException {
    private final String code;
    public ApiRouteViolation(String code, String message) { super(message); this.code = code; }
    public String code() { return code; }

    public static ApiRouteViolation invalid() {
        return new ApiRouteViolation("OPENAPI_DOCUMENT_INVALID", "OpenAPI document is invalid or unsupported");
    }

    public static ApiRouteViolation conflict() {
        return new ApiRouteViolation("API_ROUTE_CONFLICT", "Route or source changed, refresh and try again");
    }

    public static ApiRouteViolation forbiddenAddress() {
        return new ApiRouteViolation("OPENAPI_ADDRESS_DENIED", "The document or upstream is outside the HTTPS allowlist");
    }

    public static ApiRouteViolation missing() {
        return new ApiRouteViolation("API_ROUTE_NOT_FOUND", "Route or source not found");
    }

    public static void requireConfirmation(boolean confirmed) {
        if (!confirmed) throw new ApiRouteViolation("API_ROUTE_CONFIRMATION_REQUIRED", "Confirm the ACL impact before synchronizing");
    }
}
