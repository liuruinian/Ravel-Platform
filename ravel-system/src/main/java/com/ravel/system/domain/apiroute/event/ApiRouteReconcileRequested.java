package com.ravel.system.domain.apiroute.event;

public record ApiRouteReconcileRequested(String aggregateId, String routeCode, long desiredVersion,
                                          String status, boolean revokeGrants, java.time.Instant occurredAt) { }
