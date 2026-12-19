package com.ravel.system.application.rbac.query;

import com.ravel.system.infrastructure.persistence.ProductPackagePO;

import java.math.BigDecimal;

public record ProductPackageView(Long id, String code, String name, String description, BigDecimal price,
                                 String currency, String quotaJson, String status) {
    public static ProductPackageView from(ProductPackagePO product) {
        return new ProductPackageView(product.getId(), product.getCode(), product.getName(), product.getDescription(),
                product.getPrice(), product.getCurrency(), product.getQuotaJson(), product.getStatus());
    }
}
