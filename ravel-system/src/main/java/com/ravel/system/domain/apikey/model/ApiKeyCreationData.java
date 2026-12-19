package com.ravel.system.domain.apikey.model;

import java.util.Objects;

public final class ApiKeyCreationData {
    private final String tenantId;
    private final CustomerIdentity customer;
    private final AppKey appKey;
    private final EncryptedApiSecret encryptedSecret;
    private final String operator;

    private ApiKeyCreationData(Builder builder) {
        tenantId = Objects.requireNonNull(builder.tenantId, "tenantId");
        if (tenantId.isBlank()) throw new IllegalArgumentException("tenantId cannot be blank");
        customer = Objects.requireNonNull(builder.customer, "customer");
        appKey = Objects.requireNonNull(builder.appKey, "appKey");
        encryptedSecret = Objects.requireNonNull(builder.encryptedSecret, "encryptedSecret");
        operator = builder.operator == null ? "" : builder.operator;
    }
    public static Builder builder() { return new Builder(); }
    public String tenantId() { return tenantId; }
    public CustomerIdentity customer() { return customer; }
    public AppKey appKey() { return appKey; }
    public EncryptedApiSecret encryptedSecret() { return encryptedSecret; }
    public String operator() { return operator; }
    public static final class Builder {
        private String tenantId;
        private CustomerIdentity customer;
        private AppKey appKey;
        private EncryptedApiSecret encryptedSecret;
        private String operator;
        public Builder tenantId(String value) { tenantId = value; return this; }
        public Builder customer(CustomerIdentity value) { customer = value; return this; }
        public Builder appKey(AppKey value) { appKey = value; return this; }
        public Builder encryptedSecret(EncryptedApiSecret value) { encryptedSecret = value; return this; }
        public Builder operator(String value) { operator = value; return this; }
        public ApiKeyCreationData build() { return new ApiKeyCreationData(this); }
    }
}
