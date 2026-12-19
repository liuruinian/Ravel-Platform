package com.ravel.system.application.usage;

public record ApiUsagePointView(String date, long requests, long errors, long latencyMs) { }
