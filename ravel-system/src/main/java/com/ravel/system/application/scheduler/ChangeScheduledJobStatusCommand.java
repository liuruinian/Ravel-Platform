package com.ravel.system.application.scheduler;

public record ChangeScheduledJobStatusCommand(String jobId,String status) { }
