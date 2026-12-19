package com.ravel.system.infrastructure.apikey.gateway;

import com.ravel.apisix.client.ApisixAdminClient;
import java.util.function.Consumer;

/** The callback obtains plaintext only at the point of use. */
record GatewayChange(long version, Consumer<ApisixAdminClient> send) { }
