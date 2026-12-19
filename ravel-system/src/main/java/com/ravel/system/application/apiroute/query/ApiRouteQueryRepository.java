package com.ravel.system.application.apiroute.query;

import com.ravel.system.application.apikey.query.PageResult;
import com.ravel.system.application.apiroute.view.*;
import java.util.List;

public interface ApiRouteQueryRepository {
    PageResult<ApiRouteView> list(ListApiRoutesQuery query);
    List<OpenApiSourceView> sources(ListOpenApiSourcesQuery query);
    ApiRouteSyncStatusView status(GetApiRouteSyncStatusQuery query);
}
