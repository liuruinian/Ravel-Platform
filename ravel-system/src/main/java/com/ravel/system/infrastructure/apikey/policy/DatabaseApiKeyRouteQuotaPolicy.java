package com.ravel.system.infrastructure.apikey.policy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravel.common.exception.RavelException;
import com.ravel.system.application.apikey.port.ApiKeyRouteQuotaPolicy;
import com.ravel.system.infrastructure.persistence.ProductPackagePO;
import com.ravel.system.infrastructure.persistence.TenantPackagePO;
import com.ravel.system.infrastructure.persistence.mapper.ProductPackageMapper;
import com.ravel.system.infrastructure.persistence.mapper.TenantPackageMapper;
import org.springframework.stereotype.Component;

@Component
public class DatabaseApiKeyRouteQuotaPolicy implements ApiKeyRouteQuotaPolicy {
    private final TenantPackageMapper tenantPackages;
    private final ProductPackageMapper packages;
    private final ObjectMapper objectMapper;
    public DatabaseApiKeyRouteQuotaPolicy(TenantPackageMapper tenantPackages, ProductPackageMapper packages, ObjectMapper objectMapper) {
        this.tenantPackages = tenantPackages; this.packages = packages; this.objectMapper = objectMapper;
    }
    @Override public long limitFor(String tenantId) {
        TenantPackagePO assignment = tenantPackages.selectById(tenantId);
        if (assignment == null || assignment.getPackageId() == null) return 0;
        ProductPackagePO product = packages.selectById(assignment.getPackageId());
        if (product == null || product.getQuotaJson() == null || product.getQuotaJson().isBlank()) return 0;
        try {
            JsonNode node = objectMapper.readTree(product.getQuotaJson()).get("apiKeyRoutes");
            return node == null || !node.isNumber() ? 0 : Math.max(0, node.asLong());
        } catch (Exception exception) {
            throw new RavelException("PACKAGE_QUOTA_INVALID", "Product package quota configuration is invalid");
        }
    }
}
