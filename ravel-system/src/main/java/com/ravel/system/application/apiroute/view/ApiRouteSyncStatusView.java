package com.ravel.system.application.apiroute.view;

public record ApiRouteSyncStatusView(ApiRouteView route, java.util.List<GatewayTargetView> targets) { }
