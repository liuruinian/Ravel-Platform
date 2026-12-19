package com.ravel.storage.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.Set;

@ConfigurationProperties(prefix = "ravel.storage")
public class StorageProperties {
    private String endpoint = "http://127.0.0.1:9000";
    private String accessKey = "change-me";
    private String secretKey = "change-me";
    private String region = "cn-dev-1";
    private String bucket = "ravel-platform";
    private long maxFileSizeBytes = 50L * 1024 * 1024;
    private Set<String> allowedExtensions = new LinkedHashSet<>(Set.of("pdf", "png", "jpg", "jpeg", "gif", "webp", "txt", "csv", "xlsx", "docx", "zip"));
    private Set<String> allowedContentTypes = new LinkedHashSet<>(Set.of("application/pdf", "image/png", "image/jpeg", "image/gif", "image/webp", "text/plain", "text/csv", "application/zip", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"));
    private boolean virusScanEnabled = false;
    private String virusScannerHost = "127.0.0.1";
    private int virusScannerPort = 3310;
    private Duration downloadUrlTtl = Duration.ofMinutes(5);
    private int deletionWorkerBatchSize = 50;
    private int deletionWorkerMaxAttempts = 8;

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
    public String getAccessKey() { return accessKey; }
    public void setAccessKey(String accessKey) { this.accessKey = accessKey; }
    public String getSecretKey() { return secretKey; }
    public void setSecretKey(String secretKey) { this.secretKey = secretKey; }
    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
    public String getBucket() { return bucket; }
    public void setBucket(String bucket) { this.bucket = bucket; }
    public long getMaxFileSizeBytes() { return maxFileSizeBytes; }
    public void setMaxFileSizeBytes(long maxFileSizeBytes) { this.maxFileSizeBytes = maxFileSizeBytes; }
    public Set<String> getAllowedExtensions() { return allowedExtensions; }
    public void setAllowedExtensions(Set<String> allowedExtensions) { this.allowedExtensions = allowedExtensions; }
    public Set<String> getAllowedContentTypes() { return allowedContentTypes; }
    public void setAllowedContentTypes(Set<String> allowedContentTypes) { this.allowedContentTypes = allowedContentTypes; }
    public boolean isVirusScanEnabled() { return virusScanEnabled; }
    public void setVirusScanEnabled(boolean virusScanEnabled) { this.virusScanEnabled = virusScanEnabled; }
    public String getVirusScannerHost() { return virusScannerHost; }
    public void setVirusScannerHost(String virusScannerHost) { this.virusScannerHost = virusScannerHost; }
    public int getVirusScannerPort() { return virusScannerPort; }
    public void setVirusScannerPort(int virusScannerPort) { this.virusScannerPort = virusScannerPort; }
    public Duration getDownloadUrlTtl() { return downloadUrlTtl; }
    public void setDownloadUrlTtl(Duration downloadUrlTtl) { this.downloadUrlTtl = downloadUrlTtl; }
    public int getDeletionWorkerBatchSize() { return deletionWorkerBatchSize; }
    public void setDeletionWorkerBatchSize(int deletionWorkerBatchSize) { this.deletionWorkerBatchSize = deletionWorkerBatchSize; }
    public int getDeletionWorkerMaxAttempts() { return deletionWorkerMaxAttempts; }
    public void setDeletionWorkerMaxAttempts(int deletionWorkerMaxAttempts) { this.deletionWorkerMaxAttempts = deletionWorkerMaxAttempts; }
}
