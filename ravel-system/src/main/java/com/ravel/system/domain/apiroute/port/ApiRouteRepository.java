package com.ravel.system.domain.apiroute.port;

import com.ravel.system.domain.apiroute.ApiRoute;
import java.util.List;

public interface ApiRouteRepository {
    List<ApiRoute> catalog(String sourceCode, boolean lock);
    ApiRoute lock(long id);
    long activeCount(String sourceCode);
    long save(ApiRoute.Change change, String actor);
}
