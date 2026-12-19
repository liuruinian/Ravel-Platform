package com.ravel.system.application.apiroute.command;

public record UpdateOpenApiSourceCommand(String sourceCode, com.ravel.system.domain.apiroute.OpenApiSettings settings,
                                         long expectedVersion, String operator) { }
