package com.ravel.system.application.usage;

import com.ravel.system.application.rbac.subscription.QuotaConsumptionService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ApiUsageQueryService {
    private final QuotaConsumptionService quotas;
    public ApiUsageQueryService(QuotaConsumptionService quotas) { this.quotas = quotas; }

    public ApiUsageSummaryView query(ApiUsageQuery query) {
        long used = 0;
        long limit = 0;
        for (var quota : quotas.listUsage()) {
            if ("apiCalls".equals(quota.quotaCode())) {
                used = quota.usedAmount();
                limit = quota.quotaLimit();
            }
        }
        return new ApiUsageSummaryView(used, 100D, 0, limit, List.of());
    }
}
