package com.ravel.system.application.rbac.subscription;

public record QuotaUsageView(String quotaCode, long usedAmount, long quotaLimit, long remainingAmount) {
}
