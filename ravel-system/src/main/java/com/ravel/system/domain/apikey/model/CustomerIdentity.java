package com.ravel.system.domain.apikey.model;

public final class CustomerIdentity {
    private final String customerCode;
    private final String customerName;
    private final String customerType;
    private final String contactPerson;
    private final String contactPhone;
    private final String contactEmail;
    private final String region;
    private final boolean enabled;
    private final String remark;

    private CustomerIdentity(Builder builder) {
        this.customerCode = required(builder.customerCode, "customerCode", 64);
        this.customerName = required(builder.customerName, "customerName", 128);
        this.customerType = optional(builder.customerType, 32);
        this.contactPerson = optional(builder.contactPerson, 64);
        this.contactPhone = optional(builder.contactPhone, 32);
        this.contactEmail = optional(builder.contactEmail, 128);
        this.region = optional(builder.region, 64);
        this.enabled = builder.enabled;
        this.remark = optional(builder.remark, 500);
    }

    public static Builder builder() { return new Builder(); }
    public String customerCode() { return customerCode; }
    public String customerName() { return customerName; }
    public String customerType() { return customerType; }
    public String contactPerson() { return contactPerson; }
    public String contactPhone() { return contactPhone; }
    public String contactEmail() { return contactEmail; }
    public String region() { return region; }
    public String remark() { return remark; }
    public boolean enabled() { return enabled; }

    CustomerIdentity withEnabled(boolean value) {
        return builder().customerCode(customerCode).customerName(customerName).customerType(customerType)
                .contactPerson(contactPerson).contactPhone(contactPhone).contactEmail(contactEmail)
                .region(region).remark(remark).enabled(value).build();
    }

    private static String required(String value, String name, int max) {
        if (value == null) throw new ApiKeyViolation("API_KEY_CUSTOMER_INVALID", name + " is required");
        String normalized = value.trim();
        if (normalized.isEmpty() || normalized.length() > max) throw new ApiKeyViolation("API_KEY_CUSTOMER_INVALID", name + " length is invalid");
        return normalized;
    }

    private static String optional(String value, int max) {
        if (value == null) return "";
        String normalized = value.trim();
        if (normalized.length() > max) throw new ApiKeyViolation("API_KEY_CUSTOMER_INVALID", "Customer field length is invalid");
        return normalized;
    }

    public static final class Builder {
        private String customerCode;
        private String customerName;
        private String customerType;
        private String contactPerson;
        private String contactPhone;
        private String contactEmail;
        private String region;
        private boolean enabled = true;
        private String remark;
        public Builder remark(String value) { remark = value; return this; }
        public Builder customerCode(String value) { customerCode = value; return this; }
        public Builder customerName(String value) { customerName = value; return this; }
        public Builder customerType(String value) { customerType = value; return this; }
        public Builder contactPerson(String value) { contactPerson = value; return this; }
        public Builder contactPhone(String value) { contactPhone = value; return this; }
        public Builder contactEmail(String value) { contactEmail = value; return this; }
        public Builder region(String value) { region = value; return this; }
        public Builder enabled(boolean value) { enabled = value; return this; }
        public CustomerIdentity build() { return new CustomerIdentity(this); }
    }
}
