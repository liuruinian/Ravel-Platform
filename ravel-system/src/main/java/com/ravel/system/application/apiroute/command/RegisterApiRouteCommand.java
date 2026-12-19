package com.ravel.system.application.apiroute.command;

public record RegisterApiRouteCommand(String sourceCode, String routeCode, boolean confirmed, String operator) { }
