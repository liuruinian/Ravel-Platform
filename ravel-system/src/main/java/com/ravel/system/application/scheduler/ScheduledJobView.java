package com.ravel.system.application.scheduler;

import com.ravel.system.domain.scheduler.ScheduledJob;
import java.time.Instant;

public record ScheduledJobView(String id,String name,String cronExpression,String handler,String status,Instant lastRunAt,Instant nextRunAt,String lastResult){public static ScheduledJobView from(ScheduledJob job){return new ScheduledJobView(job.id(),job.name(),job.cronExpression(),job.handler(),job.status().name(),job.lastRunAt(),null,job.lastResult());}}
