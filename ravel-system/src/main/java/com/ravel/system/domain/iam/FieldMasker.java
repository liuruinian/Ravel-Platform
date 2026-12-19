package com.ravel.system.domain.iam;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Pure field transformation used by query adapters before a response leaves
 * the service boundary. It has no dependency on transport or persistence.
 */
public final class FieldMasker {
    private FieldMasker() {
    }

    public static String apply(FieldMaskPolicy policy, String value) {
        if (value == null || policy == null) {
            return value;
        }
        return switch (policy.strategy()) {
            case HIDDEN -> null;
            case HASH -> sha256(value);
            case MASK -> mask(value, replacement(policy));
            case PARTIAL -> partial(value, policy.visiblePrefix(), policy.visibleSuffix(), replacement(policy));
        };
    }

    private static String replacement(FieldMaskPolicy policy) {
        return policy.replacement() == null || policy.replacement().isEmpty() ? "*" : policy.replacement();
    }

    private static String mask(String value, String replacement) {
        return replacement.repeat(value.codePointCount(0, value.length()));
    }

    private static String partial(String value, Integer prefix, Integer suffix, String replacement) {
        int codePoints = value.codePointCount(0, value.length());
        int keepPrefix = Math.min(prefix == null ? 0 : prefix, codePoints);
        int keepSuffix = Math.min(suffix == null ? 0 : suffix, codePoints - keepPrefix);
        int prefixEnd = value.offsetByCodePoints(0, keepPrefix);
        int suffixStart = value.offsetByCodePoints(0, codePoints - keepSuffix);
        return value.substring(0, prefixEnd)
                + replacement.repeat(codePoints - keepPrefix - keepSuffix)
                + value.substring(suffixStart);
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the JDK", exception);
        }
    }
}
