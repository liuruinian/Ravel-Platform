package com.ravel.system.application.apiroute.command;

public record SyncApiRoutesCommand(String sourceCode, boolean confirmed, String expectedChecksum, String operator) { }
