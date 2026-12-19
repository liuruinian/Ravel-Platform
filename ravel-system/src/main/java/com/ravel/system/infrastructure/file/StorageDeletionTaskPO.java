package com.ravel.system.infrastructure.file;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.Instant;

@TableName("ravel_storage_deletion_task")
public class StorageDeletionTaskPO {
    @TableId private String id;
    @TableField("tenant_id") private String tenantId;
    @TableField("file_id") private String fileId;
    @TableField("object_key") private String objectKey;
    private String status;
    @TableField("attempt_count") private Integer attemptCount;
    @TableField("next_attempt_at") private Instant nextAttemptAt;
    @TableField("created_at") private Instant createdAt;
    @TableField("processed_at") private Instant processedAt;
    @TableField("last_error") private String lastError;

    public String getId() { return id; }
    public void setId(String value) { id = value; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String value) { tenantId = value; }
    public String getFileId() { return fileId; }
    public void setFileId(String value) { fileId = value; }
    public String getObjectKey() { return objectKey; }
    public void setObjectKey(String value) { objectKey = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status = value; }
    public Integer getAttemptCount() { return attemptCount; }
    public void setAttemptCount(Integer value) { attemptCount = value; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public void setNextAttemptAt(Instant value) { nextAttemptAt = value; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant value) { createdAt = value; }
    public Instant getProcessedAt() { return processedAt; }
    public void setProcessedAt(Instant value) { processedAt = value; }
    public String getLastError() { return lastError; }
    public void setLastError(String value) { lastError = value; }
}
