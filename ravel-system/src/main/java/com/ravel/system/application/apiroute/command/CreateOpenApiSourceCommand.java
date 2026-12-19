package com.ravel.system.application.apiroute.command;

public record CreateOpenApiSourceCommand(String sourceCode, com.ravel.system.domain.apiroute.OpenApiSettings settings, String operator) { }
