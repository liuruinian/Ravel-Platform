package com.ravel.system.application.rbac.subscription;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravel.security.context.TenantContext;
import com.ravel.system.domain.subscription.QuotaCode;
import com.ravel.system.infrastructure.persistence.TenantQuotaUsagePO;
import com.ravel.system.infrastructure.persistence.mapper.ProductPackageMapper;
import com.ravel.system.infrastructure.persistence.mapper.TenantPackageMapper;
import com.ravel.system.infrastructure.persistence.mapper.TenantQuotaUsageMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuotaConsumptionServiceTest {
    @Mock
    TenantQuotaUsageMapper usageMapper;
    @Mock
    TenantPackageMapper packageMapper;
    @Mock
    ProductPackageMapper productMapper;

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void consumesApiCallWithOptimisticVersion() {
        TenantContext.setTenantId("demo");
        TenantQuotaUsagePO usage = usage(4L, 100L, 0L);
        when(usageMapper.find("demo", "apiCalls")).thenReturn(usage);
        when(usageMapper.consume("demo", "apiCalls", 1L, 0L)).thenReturn(1);
        QuotaConsumptionService service = new QuotaConsumptionService(usageMapper, packageMapper, productMapper,
                new ObjectMapper());

        service.consume(QuotaCode.API_CALLS, 1);

        verify(usageMapper).ensure("demo", "apiCalls", Long.MAX_VALUE);
        verify(usageMapper).consume("demo", "apiCalls", 1L, 0L);
    }

    @Test
    void rejectsNonPositiveConsumption() {
        TenantContext.setTenantId("demo");
        QuotaConsumptionService service = new QuotaConsumptionService(usageMapper, packageMapper, productMapper,
                new ObjectMapper());

        assertThatThrownBy(() -> service.consume(QuotaCode.PROJECTS, 0))
                .hasMessageContaining("positive");
    }

    private TenantQuotaUsagePO usage(Long id, Long limit, Long version) {
        TenantQuotaUsagePO usage = new TenantQuotaUsagePO();
        usage.setTenantId("demo");
        usage.setQuotaCode("apiCalls");
        usage.setUsedAmount(id);
        usage.setQuotaLimit(limit);
        usage.setVersion(version);
        return usage;
    }
}
