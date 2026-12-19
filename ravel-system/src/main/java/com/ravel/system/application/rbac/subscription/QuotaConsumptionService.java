package com.ravel.system.application.rbac.subscription;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravel.common.exception.RavelException;
import com.ravel.security.context.TenantContext;
import com.ravel.system.domain.subscription.QuotaCode;
import com.ravel.system.infrastructure.persistence.ProductPackagePO;
import com.ravel.system.infrastructure.persistence.TenantPackagePO;
import com.ravel.system.infrastructure.persistence.TenantQuotaUsagePO;
import com.ravel.system.infrastructure.persistence.mapper.ProductPackageMapper;
import com.ravel.system.infrastructure.persistence.mapper.TenantPackageMapper;
import com.ravel.system.infrastructure.persistence.mapper.TenantQuotaUsageMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class QuotaConsumptionService {
    private static final long UNLIMITED = Long.MAX_VALUE;
    private final TenantQuotaUsageMapper usageMapper;
    private final TenantPackageMapper packageMapper;
    private final ProductPackageMapper productMapper;
    private final ObjectMapper objectMapper;

    public QuotaConsumptionService(TenantQuotaUsageMapper usageMapper, TenantPackageMapper packageMapper,
                                   ProductPackageMapper productMapper, ObjectMapper objectMapper) {
        this.usageMapper = usageMapper;
        this.packageMapper = packageMapper;
        this.productMapper = productMapper;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void consume(QuotaCode code, long amount) {
        if (amount <= 0) throw new RavelException("QUOTA_AMOUNT_INVALID", "Quota consumption amount must be positive");
        String tenantId = TenantContext.requireTenantId();
        usageMapper.ensure(tenantId, code.value(), resolveLimit(tenantId, code));
        for (int attempt = 0; attempt < 3; attempt++) {
            TenantQuotaUsagePO usage = usageMapper.find(tenantId, code.value());
            if (usage != null && usageMapper.consume(tenantId, code.value(), amount, usage.getVersion()) == 1) return;
        }
        throw new RavelException("QUOTA_EXCEEDED", "The quota has been exhausted or changed concurrently");
    }

    @Transactional
    public void release(QuotaCode code, long amount) {
        if (amount <= 0) throw new RavelException("QUOTA_AMOUNT_INVALID", "Quota release amount must be positive");
        String tenantId = TenantContext.requireTenantId();
        TenantQuotaUsagePO usage = usageMapper.find(tenantId, code.value());
        if (usage != null) usageMapper.release(tenantId, code.value(), amount, usage.getVersion());
    }

    public List<QuotaUsageView> listUsage() {
        String tenantId = TenantContext.requireTenantId();
        return usageMapper.findAll(tenantId).stream().map(usage -> new QuotaUsageView(
                usage.getQuotaCode(), usage.getUsedAmount(), usage.getQuotaLimit(),
                usage.getQuotaLimit() == UNLIMITED ? UNLIMITED : Math.max(0, usage.getQuotaLimit() - usage.getUsedAmount()))).toList();
    }

    private long resolveLimit(String tenantId, QuotaCode code) {
        TenantPackagePO assignment = packageMapper.selectById(tenantId);
        if (assignment == null || assignment.getPackageId() == null) return UNLIMITED;
        ProductPackagePO product = productMapper.selectById(assignment.getPackageId());
        if (product == null || product.getQuotaJson() == null) return UNLIMITED;
        try {
            JsonNode node = objectMapper.readTree(product.getQuotaJson()).get(code.value());
            return node == null || !node.isNumber() ? UNLIMITED : Math.max(0, node.asLong());
        } catch (Exception exception) {
            throw new RavelException("PACKAGE_QUOTA_INVALID", "Product package quota configuration is invalid");
        }
    }
}
