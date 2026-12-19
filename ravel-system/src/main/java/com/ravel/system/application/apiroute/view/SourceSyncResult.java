package com.ravel.system.application.apiroute.view;

public record SourceSyncResult(String sourceCode, int discovered, int created, int calibrated, int skipped,
                               int stale, int failed, String errorCode) { }
