package com.ravel.system.application.apiroute.view;

import java.util.List;

public record ApiRouteSyncSummaryView(int discovered, int created, int calibrated, int skipped, int stale,
                                      int failed, List<SourceSyncResult> sources) {
    public static ApiRouteSyncSummaryView summarize(List<SourceSyncResult> results) {
        return new ApiRouteSyncSummaryView(results.stream().mapToInt(SourceSyncResult::discovered).sum(),
                results.stream().mapToInt(SourceSyncResult::created).sum(),
                results.stream().mapToInt(SourceSyncResult::calibrated).sum(),
                results.stream().mapToInt(SourceSyncResult::skipped).sum(),
                results.stream().mapToInt(SourceSyncResult::stale).sum(),
                results.stream().mapToInt(SourceSyncResult::failed).sum(), List.copyOf(results));
    }
}
