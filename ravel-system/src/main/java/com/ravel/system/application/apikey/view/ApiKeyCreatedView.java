package com.ravel.system.application.apikey.view;

public record ApiKeyCreatedView(ApiKeyView apiKey, String plainSecret, boolean secretVisibleOnce) {
    @Override public String toString() { return "ApiKeyCreatedView[REDACTED]"; }
}
