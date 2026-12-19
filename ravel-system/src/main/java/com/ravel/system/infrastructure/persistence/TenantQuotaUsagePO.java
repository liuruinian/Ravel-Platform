package com.ravel.system.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.Instant;

@TableName("ravel_tenant_quota_usage")
public class TenantQuotaUsagePO {
    @TableId("tenant_id")
    private String tenantId;
    @TableField("quota_code")
    private String quotaCode;
    @TableField("used_amount")
    private Long usedAmount;
    @TableField("quota_limit")
    private Long quotaLimit;
    private Long version;
    @TableField("updated_at")
    private Instant updatedAt;

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String value) {
        tenantId = value;
    }

    public String getQuotaCode() {
        return quotaCode;
    }

    public void setQuotaCode(String value) {
        quotaCode = value;
    }

    public Long getUsedAmount() {
        return usedAmount;
    }

    public void setUsedAmount(Long value) {
        usedAmount = value;
    }

    public Long getQuotaLimit() {
        return quotaLimit;
    }

    public void setQuotaLimit(Long value) {
        quotaLimit = value;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long value) {
        version = value;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant value) {
        updatedAt = value;
    }
}
