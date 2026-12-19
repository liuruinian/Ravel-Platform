package com.ravel.system.domain.apiroute;

import java.util.Objects;

/** Global source. An immutable code separates route identities across independent documents. */
public final class OpenApiSource {
    private final String code;
    private OpenApiSettings settings;
    private long version;
    private boolean deleted;

    private OpenApiSource(String code, OpenApiSettings settings, long version) {
        if (code == null || !code.matches("[A-Za-z0-9_-]{1,128}")) {
            throw new ApiRouteViolation("OPENAPI_SOURCE_INVALID", "Invalid source code");
        }
        this.code = code;
        this.settings = Objects.requireNonNull(settings);
        this.version = version;
    }

    public static OpenApiSource create(String code, OpenApiSettings settings) {
        return new OpenApiSource(code, settings, 0);
    }

    public static OpenApiSource restore(String code, OpenApiSettings settings, long version) {
        return new OpenApiSource(code, settings, version);
    }

    public void edit(long expected, OpenApiSettings settings) {
        requireVersion(expected);
        this.settings = Objects.requireNonNull(settings);
        version++;
    }

    public void remove(long expected, long activeRoutes) {
        requireVersion(expected);
        if (activeRoutes > 0) {
            throw new ApiRouteViolation("OPENAPI_ACTIVE_ROUTES", "Disable active routes before deleting this source");
        }
        deleted = true;
        version++;
    }

    public void requireSync(boolean confirmed) {
        ApiRouteViolation.requireConfirmation(confirmed);
        requireEnabled();
    }

    public void requireEnabled() {
        if (deleted || !settings.enabled()) {
            throw new ApiRouteViolation("OPENAPI_SOURCE_DISABLED", "The source is disabled");
        }
    }

    public void requireVersion(long expected) {
        if (deleted || expected != version) throw ApiRouteViolation.conflict();
    }

    public String code() { return code; }
    public OpenApiSettings settings() { return settings; }
    public long version() { return version; }
    public boolean deleted() { return deleted; }
}
