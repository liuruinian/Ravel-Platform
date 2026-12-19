package com.ravel.system.domain.apikey.model;

import java.util.Objects;
import java.util.regex.Pattern;

public record AppKey(String value) {
    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9._:@-]{1,128}");

    public AppKey {
        Objects.requireNonNull(value, "appKey");
        if (!SAFE.matcher(value).matches()) throw new IllegalArgumentException("AppKey contains unsafe characters");
    }

    public static AppKey of(String value) { return new AppKey(value); }
}
