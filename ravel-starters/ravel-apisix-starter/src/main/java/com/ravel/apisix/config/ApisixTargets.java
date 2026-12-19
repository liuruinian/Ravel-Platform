package com.ravel.apisix.config;

import com.ravel.apisix.client.ApisixAdminClient;
import java.util.List;

public record ApisixTargets(List<ApisixAdminClient> clients) {
    public ApisixTargets {
        clients = List.copyOf(clients);
        if (clients.stream().map(ApisixAdminClient::targetCode).distinct().count() != clients.size()) {
            throw new IllegalArgumentException("Duplicate APISIX target code");
        }
    }
}
