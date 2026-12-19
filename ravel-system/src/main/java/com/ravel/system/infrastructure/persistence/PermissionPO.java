package com.ravel.system.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.Instant;

@TableName("ravel_permission")
public class PermissionPO {
    @TableId
    private Long id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("permission_code")
    private String permissionCode;
    @TableField("permission_type")
    private String permissionType;
    @TableField("resource_code")
    private String resourceCode;
    @TableField("action_code")
    private String actionCode;
    @TableField("row_policy_mode")
    private String rowPolicyMode;
    @TableField("row_policy_expression")
    private String rowPolicyExpression;
    @TableField("field_name")
    private String fieldName;
    @TableField("field_mask_strategy")
    private String fieldMaskStrategy;
    @TableField("field_mask_prefix")
    private Integer fieldMaskPrefix;
    @TableField("field_mask_suffix")
    private Integer fieldMaskSuffix;
    @TableField("field_mask_replacement")
    private String fieldMaskReplacement;
    private String status;
    @TableField("deleted_at")
    private Instant deletedAt;
    @TableField("created_at")
    private Instant createdAt;
    @TableField("updated_at")
    private Instant updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long value) {
        id = value;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String value) {
        tenantId = value;
    }

    public String getPermissionCode() {
        return permissionCode;
    }

    public void setPermissionCode(String value) {
        permissionCode = value;
    }

    public String getPermissionType() {
        return permissionType;
    }

    public void setPermissionType(String value) {
        permissionType = value;
    }

    public String getResourceCode() {
        return resourceCode;
    }

    public void setResourceCode(String value) {
        resourceCode = value;
    }

    public String getActionCode() {
        return actionCode;
    }

    public void setActionCode(String value) {
        actionCode = value;
    }

    public String getRowPolicyMode() {
        return rowPolicyMode;
    }

    public void setRowPolicyMode(String value) {
        rowPolicyMode = value;
    }

    public String getRowPolicyExpression() {
        return rowPolicyExpression;
    }

    public void setRowPolicyExpression(String value) {
        rowPolicyExpression = value;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String value) {
        fieldName = value;
    }

    public String getFieldMaskStrategy() {
        return fieldMaskStrategy;
    }

    public void setFieldMaskStrategy(String value) {
        fieldMaskStrategy = value;
    }

    public Integer getFieldMaskPrefix() {
        return fieldMaskPrefix;
    }

    public void setFieldMaskPrefix(Integer value) {
        fieldMaskPrefix = value;
    }

    public Integer getFieldMaskSuffix() {
        return fieldMaskSuffix;
    }

    public void setFieldMaskSuffix(Integer value) {
        fieldMaskSuffix = value;
    }

    public String getFieldMaskReplacement() {
        return fieldMaskReplacement;
    }

    public void setFieldMaskReplacement(String value) {
        fieldMaskReplacement = value;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String value) {
        status = value;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(Instant value) {
        deletedAt = value;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant value) {
        createdAt = value;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant value) {
        updatedAt = value;
    }
}
