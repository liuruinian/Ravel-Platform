package com.ravel.system.infrastructure.event;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.Instant;

@TableName(value = "ravel_outbox_event", autoResultMap = true)
public class OutboxEventPO {
    @TableId
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("aggregate_type")
    private String aggregateType;
    @TableField("aggregate_id")
    private String aggregateId;
    @TableField("event_type")
    private String eventType;
    @TableField("schema_version")
    private Integer schemaVersion;
    @TableField("payload")
    private String payload;
    private String status;
    @TableField("retry_count")
    private Integer retryCount;
    @TableField("next_retry_at")
    private Instant nextRetryAt;
    @TableField("published_at")
    private Instant publishedAt;
    @TableField("last_error")
    private String lastError;
    @TableField("occurred_at")
    private Instant occurredAt;

    public String getId() {
        return id;
    }

    public void setId(String value) {
        id = value;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String value) {
        tenantId = value;
    }

    public String getAggregateType() {
        return aggregateType;
    }

    public void setAggregateType(String value) {
        aggregateType = value;
    }

    public String getAggregateId() {
        return aggregateId;
    }

    public void setAggregateId(String value) {
        aggregateId = value;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String value) {
        eventType = value;
    }

    public Integer getSchemaVersion() {
        return schemaVersion;
    }

    public void setSchemaVersion(Integer value) {
        schemaVersion = value;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String value) {
        payload = value;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String value) {
        status = value;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer value) {
        retryCount = value;
    }

    public Instant getNextRetryAt() {
        return nextRetryAt;
    }

    public void setNextRetryAt(Instant value) {
        nextRetryAt = value;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(Instant value) {
        publishedAt = value;
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String value) {
        lastError = value;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(Instant value) {
        occurredAt = value;
    }
}
