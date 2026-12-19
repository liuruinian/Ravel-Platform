package com.ravel.system.application.apikey.command;

import com.ravel.system.domain.apikey.model.CustomerIdentity;

public record ApiKeyProfile(String customerCode, String customerName, String customerType, String contactPerson,
                            String contactPhone, String contactEmail, String region, String remark) {
    public CustomerIdentity toCustomer() {
        return CustomerIdentity.builder().customerCode(customerCode).customerName(customerName)
                .customerType(customerType).contactPerson(contactPerson).contactPhone(contactPhone)
                .contactEmail(contactEmail).region(region).remark(remark).build();
    }
}
