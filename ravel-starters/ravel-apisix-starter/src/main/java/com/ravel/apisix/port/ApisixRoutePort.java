package com.ravel.apisix.port;

import com.ravel.apisix.model.ApisixRoute;

public interface ApisixRoutePort {
    void upsertRoute(ApisixRoute route);
    void deleteRoute(String routeId);
}
