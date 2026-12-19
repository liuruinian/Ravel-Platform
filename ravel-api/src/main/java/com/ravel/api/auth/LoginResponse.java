package com.ravel.api.auth;

import java.time.Instant;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, String tenantId, Instant issuedAt) {
}
