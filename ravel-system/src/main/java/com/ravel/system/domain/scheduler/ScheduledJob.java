package com.ravel.system.domain.scheduler;

import java.time.Instant;

public final class ScheduledJob {
    private final String id; private final String tenantId; private final String name; private final String cronExpression; private final String handler; private JobStatus status; private Instant lastRunAt; private String lastResult;
    private ScheduledJob(String id,String tenantId,String name,String cronExpression,String handler,JobStatus status,Instant lastRunAt,String lastResult){this.id=id;this.tenantId=tenantId;this.name=name;this.cronExpression=cronExpression;this.handler=handler;this.status=status;this.lastRunAt=lastRunAt;this.lastResult=lastResult;}
    public static ScheduledJob create(String id,String tenantId,String name,String cronExpression,String handler){if(tenantId==null||tenantId.isBlank()||name==null||name.isBlank()||cronExpression==null||cronExpression.isBlank()||handler==null||handler.isBlank())throw new IllegalArgumentException("Scheduled job tenant, name, cron and handler are required");return new ScheduledJob(id,tenantId,name,cronExpression,handler,JobStatus.RUNNING,null,null);}
    public static ScheduledJob restore(String id,String tenantId,String name,String cronExpression,String handler,JobStatus status,Instant lastRunAt,String lastResult){return new ScheduledJob(id,tenantId,name,cronExpression,handler,status,lastRunAt,lastResult);}
    public void changeStatus(JobStatus next){if(next==null)throw new IllegalArgumentException("Job status is required");status=next;}
    public void markManualRun(Instant at){lastRunAt=at;lastResult="MANUAL_TRIGGERED";}
    public String id(){return id;} public String tenantId(){return tenantId;} public String name(){return name;} public String cronExpression(){return cronExpression;} public String handler(){return handler;} public JobStatus status(){return status;} public Instant lastRunAt(){return lastRunAt;} public String lastResult(){return lastResult;}
}
