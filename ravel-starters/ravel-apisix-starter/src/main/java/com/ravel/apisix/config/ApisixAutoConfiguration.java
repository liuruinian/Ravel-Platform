package com.ravel.apisix.config;

import com.ravel.apisix.client.ApisixAdminClient;
import com.ravel.apisix.client.WebClientApisixAdminClient;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;

@AutoConfiguration
@EnableConfigurationProperties(ApisixProperties.class)
public class ApisixAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    public ApisixTargets apisixTargets(ApisixProperties properties) {
        if (!properties.isEnabled()) return new ApisixTargets(List.of());
        var clients = new ArrayList<ApisixAdminClient>();
        for (var target : properties.getTargets()) {
            if (!target.isEnabled()) continue;
            target.inherit(properties);
            clients.add(new WebClientApisixAdminClient(target, WebClient.builder()));
        }
        if (clients.isEmpty()) throw new IllegalArgumentException("APISIX enabled without any active target");
        return new ApisixTargets(clients);
    }
}
