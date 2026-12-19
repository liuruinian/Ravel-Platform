package com.ravel.system.application.apiroute.view;

public record GatewayTargetView(String targetCode, String status, int attemptCount, String lastError, String updatedAt) { }
