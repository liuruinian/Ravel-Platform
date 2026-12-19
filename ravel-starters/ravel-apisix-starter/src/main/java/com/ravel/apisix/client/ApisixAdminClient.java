package com.ravel.apisix.client;

import com.ravel.apisix.port.ApisixConsumerPort;
import com.ravel.apisix.port.ApisixRoutePort;

/** One logical APISIX cluster, regardless of the number of data-plane replicas. */
public interface ApisixAdminClient extends ApisixConsumerPort, ApisixRoutePort {
    String targetCode();
}
