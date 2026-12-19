package com.ravel.system.application.rbac.subscription;

import com.ravel.system.application.apikey.port.ApiKeyLifecycle;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravel.common.exception.RavelException;
import com.ravel.security.context.TenantContext;
import com.ravel.system.application.rbac.RbacApplicationService;
import com.ravel.system.domain.subscription.QuotaCode;
import com.ravel.system.infrastructure.persistence.ProductPackagePO;
import com.ravel.system.infrastructure.persistence.TenantPackagePO;
import com.ravel.system.infrastructure.persistence.TenantQuotaUsagePO;
import com.ravel.system.infrastructure.persistence.UserPO;
import com.ravel.system.infrastructure.persistence.mapper.ProductPackageMapper;
import com.ravel.system.infrastructure.persistence.mapper.TenantPackageMapper;
import com.ravel.system.infrastructure.persistence.mapper.TenantQuotaUsageMapper;
import com.ravel.system.infrastructure.persistence.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

@Service
public class SubscriptionApplicationService {
    private final ApiKeyLifecycle apiKeys;
    private final ProductPackageMapper packages;
    private final TenantPackageMapper tenantPackages;
    private final UserMapper users;
    private final TenantQuotaUsageMapper quotaUsage;
    private final ObjectMapper objectMapper;
    private final int graceDays;
    private final int defaultDays;
    private final int remediationDays;

    public SubscriptionApplicationService(ProductPackageMapper packages,
                                          TenantPackageMapper tenantPackages,
                                          UserMapper users,
                                          TenantQuotaUsageMapper quotaUsage,
                                          ObjectMapper objectMapper,
                                          @Value("${ravel.subscription.grace-days:7}") int graceDays,
                                          @Value("${ravel.subscription.default-days:365}") int defaultDays,
                                          @Value("${ravel.subscription.downgrade-remediation-days:30}") int remediationDays, ApiKeyLifecycle apiKeys) {
        this.apiKeys = apiKeys;
        this.packages = packages;
        this.tenantPackages = tenantPackages;
        this.users = users;
        this.quotaUsage = quotaUsage;
        this.objectMapper = objectMapper;
        this.graceDays = graceDays;
        this.defaultDays = defaultDays;
        this.remediationDays = remediationDays;
    }

    private String tenantId() {
        return TenantContext.requireTenantId();
    }

    public List<ProductPackagePO> listPackages() {
        return packages.selectList(new LambdaQueryWrapper<ProductPackagePO>()
                .eq(ProductPackagePO::getStatus, "ACTIVE")
                .orderByAsc(ProductPackagePO::getId));
    }

    @Transactional
    public ProductPackagePO savePackage(RbacApplicationService.ProductPackageCommand command) {
        ProductPackagePO product = new ProductPackagePO();
        product.setCode(command.code());
        product.setName(command.name());
        product.setDescription(command.description());
        product.setPrice(command.price());
        product.setCurrency(command.currency() == null ? "CNY" : command.currency());
        product.setQuotaJson(command.quotaJson() == null ? "{}" : command.quotaJson());
        product.setStatus("ACTIVE");
        packages.insert(product);
        return product;
    }

    @Transactional
    public TenantPackagePO assignPackage(Long packageId) {
        ProductPackagePO product = packages.selectById(packageId);
        if (product == null || !"ACTIVE".equalsIgnoreCase(product.getStatus())) {
            throw new RavelException("PACKAGE_NOT_FOUND", "Active product package not found");
        }
        String tenant = tenantId();
        Instant now = Instant.now();
        TenantPackagePO assignment = tenantPackages.selectOne(new LambdaQueryWrapper<TenantPackagePO>()
                .eq(TenantPackagePO::getTenantId, tenant)
                .isNull(TenantPackagePO::getDeletedAt));
        long activeUsers = users.selectCount(new LambdaQueryWrapper<UserPO>()
                .eq(UserPO::getTenantId, tenant)
                .eq(UserPO::getStatus, "ACTIVE")
                .isNull(UserPO::getDeletedAt));
        Long userLimit = readQuota(product.getQuotaJson(), QuotaCode.USERS.value());
        Instant expiresAt = now.plusSeconds(defaultDays * 86400L);
        if (assignment == null) {
            assignment = new TenantPackagePO();
            assignment.setTenantId(tenant);
            assignment.setStartsAt(now);
            assignment.setExpiresAt(expiresAt);
            assignment.setGraceUntil(expiresAt.plusSeconds(graceDays * 86400L));
            assignment.setStatus("ACTIVE");
            assignment.setQuotaState("NORMAL");
            assignment.setPackageId(packageId);
            tenantPackages.insert(assignment);
        } else {
            assignment.setPackageId(packageId);
            assignment.setStartsAt(now);
            assignment.setExpiresAt(expiresAt);
            assignment.setGraceUntil(expiresAt.plusSeconds(graceDays * 86400L));
            assignment.setStatus("ACTIVE");
            if (hasQuotaOverage(tenant, product)) {
                assignment.setQuotaState("DOWNGRADE_REMEDIATION");
                assignment.setRemediationUntil(now.plusSeconds(remediationDays * 86400L));
            } else {
                assignment.setQuotaState("NORMAL");
                assignment.setRemediationUntil(null);
            }
            tenantPackages.updateById(assignment);
        }
        syncQuotaUsage(tenant, product, activeUsers);
        apiKeys.tenantChanged(tenant, "SubscriptionChanged");
        return assignment;
    }

    private void syncQuotaUsage(String tenant, ProductPackagePO product, long activeUsers) {
        for (QuotaCode code : EnumSet.allOf(QuotaCode.class)) {
            Long limit = readQuota(product.getQuotaJson(), code.value());
            if (limit == null) continue;
            TenantQuotaUsagePO usage = quotaUsage.selectOne(new LambdaQueryWrapper<TenantQuotaUsagePO>()
                    .eq(TenantQuotaUsagePO::getTenantId, tenant)
                    .eq(TenantQuotaUsagePO::getQuotaCode, code.value()));
            long used = usage == null ? 0 : usage.getUsedAmount() == null ? 0 : usage.getUsedAmount();
            if (code == QuotaCode.USERS) used = activeUsers;
            if (usage == null) {
                usage = new TenantQuotaUsagePO();
                usage.setTenantId(tenant);
                usage.setQuotaCode(code.value());
                usage.setUsedAmount(used);
                usage.setQuotaLimit(limit);
                usage.setVersion(0L);
                quotaUsage.insert(usage);
            } else {
                quotaUsage.setUsage(tenant, code.value(), used, limit);
            }
        }
    }

    private boolean hasQuotaOverage(String tenant, ProductPackagePO product) {
        for (QuotaCode code : EnumSet.allOf(QuotaCode.class)) {
            Long limit = readQuota(product.getQuotaJson(), code.value());
            if (limit == null) continue;
            TenantQuotaUsagePO usage = quotaUsage.selectOne(new LambdaQueryWrapper<TenantQuotaUsagePO>()
                    .eq(TenantQuotaUsagePO::getTenantId, tenant)
                    .eq(TenantQuotaUsagePO::getQuotaCode, code.value()));
            if (usage != null && usage.getUsedAmount() != null && usage.getUsedAmount() > limit) return true;
            if (code == QuotaCode.USERS) {
                long usersNow = users.selectCount(new LambdaQueryWrapper<UserPO>()
                        .eq(UserPO::getTenantId, tenant).eq(UserPO::getStatus, "ACTIVE")
                        .isNull(UserPO::getDeletedAt));
                if (usersNow > limit) return true;
            }
        }
        return false;
    }

    public void assertUserCreationAllowed(String tenant) {
        TenantPackagePO assignment = tenantPackages.selectOne(new LambdaQueryWrapper<TenantPackagePO>()
                .eq(TenantPackagePO::getTenantId, tenant)
                .isNull(TenantPackagePO::getDeletedAt));
        if (assignment != null && "DOWNGRADE_REMEDIATION".equals(assignment.getQuotaState())) {
            throw new RavelException("QUOTA_REMEDIATION_REQUIRED",
                    "The tenant is in a downgrade remediation state and cannot create more users");
        }
        if (assignment == null || assignment.getPackageId() == null) {
            return;
        }
        ProductPackagePO product = packages.selectById(assignment.getPackageId());
        Long limit = product == null ? null : readQuota(product.getQuotaJson(), "users");
        if (limit == null) {
            return;
        }
        long activeUsers = users.selectCount(new LambdaQueryWrapper<UserPO>()
                .eq(UserPO::getTenantId, tenant)
                .eq(UserPO::getStatus, "ACTIVE")
                .isNull(UserPO::getDeletedAt));
        if (activeUsers >= limit) {
            throw new RavelException("USER_QUOTA_EXCEEDED", "The current subscription user quota has been reached");
        }
    }

    public TenantPackagePO currentPackage() {
        return tenantPackages.selectOne(new LambdaQueryWrapper<TenantPackagePO>()
                .eq(TenantPackagePO::getTenantId, tenantId())
                .isNull(TenantPackagePO::getDeletedAt));
    }

    private Long readQuota(String quotaJson, String quotaCode) {
        if (quotaJson == null || quotaJson.isBlank()) {
            return null;
        }
        try {
            JsonNode value = objectMapper.readTree(quotaJson).get(quotaCode);
            return value == null || !value.isNumber() ? null : value.asLong();
        } catch (Exception exception) {
            throw new RavelException("PACKAGE_QUOTA_INVALID", "Product package quota configuration is invalid");
        }
    }
}
