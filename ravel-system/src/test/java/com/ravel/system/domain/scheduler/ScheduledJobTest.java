package com.ravel.system.domain.scheduler;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScheduledJobTest {
    @Test
    void changesStatusAndRecordsManualRun() {
        ScheduledJob job = ScheduledJob.create("j1", "demo", "Cleanup", "0 0 2 * * ?", "tenantCleanupWorker");
        job.changeStatus(JobStatus.PAUSED);
        job.markManualRun(Instant.parse("2026-12-19T00:00:00Z"));
        assertEquals(JobStatus.PAUSED, job.status());
        assertEquals("MANUAL_TRIGGERED", job.lastResult());
    }
}
