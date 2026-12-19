package com.ravel.system.application.apikey.query;

import com.ravel.system.application.apikey.view.GatewaySyncFailureView;

public interface GatewaySyncQueryRepository {
    PageResult<GatewaySyncFailureView> listFailures(ListApiGatewaySyncFailuresQuery query);
}
