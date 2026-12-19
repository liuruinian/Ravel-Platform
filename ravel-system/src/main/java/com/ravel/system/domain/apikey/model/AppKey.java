package com.ravel.system.domain.apikey.model;

import java.util.regex.Pattern;

public record AppKey(String value) {
    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9_-]{1,128}");

    public AppKey {
        if (value == null || !SAFE.matcher(value).matches()) {
            throw new ApiKeyViolation("API_KEY_INVALID_NAME", "Use 1–128 letters, digits, hyphens or underscores");
        }
    }

    public static AppKey of(String value) { return new AppKey(value); }
}
