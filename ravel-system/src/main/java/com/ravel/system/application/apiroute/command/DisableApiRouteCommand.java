package com.ravel.system.application.apiroute.command;

public record DisableApiRouteCommand(long routeId, long expectedVersion, String operator) { }
