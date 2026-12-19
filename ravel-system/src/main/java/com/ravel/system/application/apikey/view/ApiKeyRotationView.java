package com.ravel.system.application.apikey.view;

public record ApiKeyRotationView(ApiKeyView apiKey, String plainSecret, boolean secretVisibleOnce) {
    @Override public String toString() { return "ApiKeyRotationView[REDACTED]"; }
}
