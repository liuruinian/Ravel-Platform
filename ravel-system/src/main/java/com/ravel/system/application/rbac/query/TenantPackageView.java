package com.ravel.system.application.rbac.query;

import com.ravel.system.infrastructure.persistence.TenantPackagePO;

import java.time.Instant;

public record TenantPackageView(String tenantId, Long packageId, String status, Instant startsAt, Instant expiresAt,
                                Instant graceUntil, String quotaState, Instant remediationUntil) {
    public static TenantPackageView from(TenantPackagePO assignment) {
        if (assignment == null) return null;
        return new TenantPackageView(assignment.getTenantId(), assignment.getPackageId(), assignment.getStatus(),
                assignment.getStartsAt(), assignment.getExpiresAt(), assignment.getGraceUntil(),
                assignment.getQuotaState(), assignment.getRemediationUntil());
    }
}
