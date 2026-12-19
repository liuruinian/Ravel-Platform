package com.ravel.system.infrastructure.scheduler;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.Instant;

@TableName("ravel_scheduled_job")
public class ScheduledJobPO { @TableId private String id; private String tenantId; private String name; private String cronExpression; private String handler; private String retryPolicy; private String status; private Instant lastRunAt; private String lastResult; public String getId(){return id;}public void setId(String v){id=v;}public String getTenantId(){return tenantId;}public void setTenantId(String v){tenantId=v;}public String getName(){return name;}public void setName(String v){name=v;}public String getCronExpression(){return cronExpression;}public void setCronExpression(String v){cronExpression=v;}public String getHandler(){return handler;}public void setHandler(String v){handler=v;}public String getRetryPolicy(){return retryPolicy;}public void setRetryPolicy(String v){retryPolicy=v;}public String getStatus(){return status;}public void setStatus(String v){status=v;}public Instant getLastRunAt(){return lastRunAt;}public void setLastRunAt(Instant v){lastRunAt=v;}public String getLastResult(){return lastResult;}public void setLastResult(String v){lastResult=v;} }
