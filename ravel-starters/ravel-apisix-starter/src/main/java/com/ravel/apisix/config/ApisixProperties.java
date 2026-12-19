package com.ravel.apisix.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "ravel.apisix")
public class ApisixProperties {
    private boolean enabled = false;
    private List<Target> targets = new ArrayList<>();
    private Duration connectTimeout = Duration.ofSeconds(3);
    private Duration readTimeout = Duration.ofSeconds(10);
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public List<Target> getTargets() { return targets; }
    public void setTargets(List<Target> targets) { this.targets = targets == null ? new ArrayList<>() : targets; }
    public Duration getConnectTimeout() { return connectTimeout; }
    public void setConnectTimeout(Duration connectTimeout) { this.connectTimeout = connectTimeout; }
    public Duration getReadTimeout() { return readTimeout; }
    public void setReadTimeout(Duration readTimeout) { this.readTimeout = readTimeout; }
    public static class Target {
        private String code;
        private String adminUrl;
        private String adminApiKey;
        private boolean enabled = true;
        private Duration connectTimeout;
        private Duration readTimeout;
        public Duration getConnectTimeout() { return connectTimeout == null ? Duration.ofSeconds(2) : connectTimeout; }
        public void setConnectTimeout(Duration timeout) { connectTimeout = timeout; }
        public Duration getReadTimeout() { return readTimeout == null ? Duration.ofSeconds(5) : readTimeout; }
        public void setReadTimeout(Duration timeout) { readTimeout = timeout; }

        void inherit(ApisixProperties properties) {
            if (connectTimeout == null) connectTimeout = properties.getConnectTimeout();
            if (readTimeout == null) readTimeout = properties.getReadTimeout();
        }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getAdminUrl() { return adminUrl; }
        public void setAdminUrl(String adminUrl) { this.adminUrl = adminUrl; }
        public String getAdminApiKey() { return adminApiKey; }
        public void setAdminApiKey(String adminApiKey) { this.adminApiKey = adminApiKey; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }
}
