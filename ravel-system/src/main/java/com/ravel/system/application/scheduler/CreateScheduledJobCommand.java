package com.ravel.system.application.scheduler;

public record CreateScheduledJobCommand(String name,String cronExpression,String handler,String retryPolicy) { }
