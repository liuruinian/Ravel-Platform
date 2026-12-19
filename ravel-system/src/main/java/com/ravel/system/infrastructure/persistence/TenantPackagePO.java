package com.ravel.system.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.Instant;

@TableName("ravel_tenant_package")
public class TenantPackagePO {
    @TableId("tenant_id")
    private String tenantId;
    @TableField("package_id")
    private Long packageId;
    private String status;
    @TableField("starts_at")
    private Instant startsAt;
    @TableField("expires_at")
    private Instant expiresAt;
    @TableField("grace_until")
    private Instant graceUntil;
    @TableField("deleted_at")
    private Instant deletedAt;
    @TableField("quota_state")
    private String quotaState;
    @TableField("remediation_until")
    private Instant remediationUntil;

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String v) {
        tenantId = v;
    }

    public Long getPackageId() {
        return packageId;
    }

    public void setPackageId(Long v) {
        packageId = v;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String v) {
        status = v;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public void setStartsAt(Instant v) {
        startsAt = v;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant v) {
        expiresAt = v;
    }

    public Instant getGraceUntil() {
        return graceUntil;
    }

    public void setGraceUntil(Instant v) {
        graceUntil = v;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(Instant v) {
        deletedAt = v;
    }

    public String getQuotaState() {
        return quotaState;
    }

    public void setQuotaState(String v) {
        quotaState = v;
    }

    public Instant getRemediationUntil() {
        return remediationUntil;
    }

    public void setRemediationUntil(Instant v) {
        remediationUntil = v;
    }
}
