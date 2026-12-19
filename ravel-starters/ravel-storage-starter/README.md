# Ravel Storage Starter

`ravel-storage-starter` 为 Ravel 微服务提供租户隔离的文件能力。业务服务只需要实现 `StorageFileRepository`、`StorageDeletionTaskRepository` 和 `StorageOutboxEventPublisher` 三个持久化端口，就可以获得统一的文件应用服务。

## 能力

- 文件元数据和删除任务可以与业务事务一起写入
- 事务提交后由 Outbox Relay 和删除 Worker 异步处理 MinIO 对象
- 删除失败按指数退避重试，超过次数进入 `DEAD` 状态
- MinIO 短期预签名下载 URL
- 可选 ClamAV `INSTREAM` 病毒扫描
- 文件大小、扩展名和内容类型白名单
- 所有文件操作依赖 `TenantContext`

## 配置

```yaml
ravel:
  storage:
    endpoint: ${MINIO_ENDPOINT:http://127.0.0.1:9000}
    access-key: ${MINIO_ACCESS_KEY:change-me}
    secret-key: ${MINIO_SECRET_KEY:change-me}
    region: ${MINIO_REGION:cn-dev-1}
    bucket: ${MINIO_BUCKET:ravel-platform}
    max-file-size-bytes: 52428800
    virus-scan-enabled: false
    virus-scanner-host: 127.0.0.1
    virus-scanner-port: 3310
    download-url-ttl: 5m
    deletion-worker-batch-size: 50
    deletion-worker-max-attempts: 8
```

生产环境建议开启病毒扫描。扫描器不可用时上传会失败，避免把未经检查的内容写入对象存储。
