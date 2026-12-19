package com.ravel.system.application.apikey.view;

public record ApiKeySummaryView(long total, long bound, long pending, long failed, boolean gatewayConfigured) { }
