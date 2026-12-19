package com.ravel.system.application.apiroute.command;

public record DeleteOpenApiSourceCommand(String sourceCode, long expectedVersion, String operator) { }
