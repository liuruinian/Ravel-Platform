package com.ravel.system.application.usage;

import java.util.List;

public record ApiUsageSummaryView(long totalRequests, double successRate, long averageLatencyMs,
                                  long quotaLimit, List<ApiUsagePointView> points) { }
