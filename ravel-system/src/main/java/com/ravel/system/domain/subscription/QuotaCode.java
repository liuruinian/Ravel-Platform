package com.ravel.system.domain.subscription;

public enum QuotaCode {
    USERS("users"), STORAGE_GB("storageGb"), PROJECTS("projects"), API_CALLS("apiCalls");

    private final String value;

    QuotaCode(String value) {
        this.value = value;
    }

    public static QuotaCode parse(String raw) {
        for (QuotaCode code : values()) {
            if (code.value.equals(raw) || code.name().equalsIgnoreCase(raw)) return code;
        }
        throw new IllegalArgumentException("Unsupported quota code: " + raw);
    }

    public String value() {
        return value;
    }
}
