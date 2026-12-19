# Ravel 运营工具领域与接口契约

本文件约束授权中心、文件管理、代码生成、调度任务和 API 调用量页面的领域边界。前端只负责参数采集、视图展示和接口状态反馈，业务规则由服务端领域与应用层执行。

## 授权中心

### 聚合边界

- `Role` 聚合维护当前租户的角色策略和角色菜单关系。
- `UserAccount` 聚合维护当前租户用户和用户角色关系。
- `Menu` 作为授权资源实体，必须属于当前租户，已删除节点不能继续授权。

### 命令

- `AssignRoleMenusCommand` 写入角色菜单关系。
- `AssignUserRolesCommand` 写入用户角色关系。

### 查询

- `GetRoleMenuIdsQuery` 返回角色已授权菜单 ID。
- `GetUserRoleIdsQuery` 返回用户已分配角色 ID。

### 接口

```text
GET  /api/system/roles/{id}/menus
PUT  /api/system/roles/{id}/menus       { "ids": [1, 2] }
GET  /api/system/users/{id}/roles
PUT  /api/system/users/{id}/roles       { "ids": [3, 4] }
```

## 文件管理

### 聚合边界

`ManagedFile` 只保存租户级文件元数据和对象键。它携带租户归属并在删除前执行归属校验。文件二进制通过 starter 的 `ObjectStorageClient` 端口访问，MinIO SDK 只能出现在 Infrastructure 层。`ravel-storage-starter` 可以被其他微服务复用，业务服务只需要实现文件仓储、删除任务仓储和 Outbox 发布端口。

### 命令与查询

- `UploadFileCommand` 校验租户、文件大小、内容类型和对象键生成规则。
- `DeleteFileCommand` 软删除文件元数据，并通过领域事件异步删除对象。
- `ListFileAssetsQuery` 返回文件查询视图，禁止跨租户读取。

```text
GET    /api/files/assets
POST   /api/files/assets            multipart/form-data file
DELETE /api/files/assets/{id}
GET    /api/files/assets/{id}/download-url
```

上传策略由 `ravel.storage` 配置统一控制，包含最大字节数、扩展名和内容类型白名单。开启 `RAVEL_STORAGE_VIRUS_SCAN_ENABLED` 后使用 ClamAV INSTREAM 协议扫描，扫描服务不可用时上传失败。下载接口只返回默认 5 分钟有效的预签名 URL，URL 有效期上限为 7 天。

上传成功会在文件元数据事务中写入 `StorageFileUploaded` Outbox 记录。删除命令只软删除元数据并写入 `StorageFileDeletionRequested` 记录和删除任务，提交后由 Worker 异步删除 MinIO 对象。Worker 失败会按指数退避重试，超过 `RAVEL_STORAGE_DELETION_MAX_ATTEMPTS` 后把任务写入 `ravel_storage_deletion_dead_letter`，供运维补偿和审计查询。

## 代码生成

### 聚合边界

`GeneratorProject` 保存数据库类型、表名、Java 包名和模板策略。生成器只输出代码草稿，不能直接修改业务数据库或覆盖领域文件。

### 命令与查询

- `CreateGeneratorProjectCommand`
- `PreviewGeneratorProjectQuery`
- `GenerateProjectCommand`
- `ListGeneratorProjectsQuery`

```text
GET  /api/generator/projects
POST /api/generator/projects
POST /api/generator/projects/{id}/preview
POST /api/generator/projects/{id}/generate
```

## 调度任务

### 聚合边界

`ScheduledJob` 维护 Cron 表达式、处理器标识、暂停状态和重试策略。调度器只能执行白名单处理器，不能接受任意类名或任意脚本。

### 命令与查询

- `CreateScheduledJobCommand`
- `ChangeScheduledJobStatusCommand`
- `RunScheduledJobCommand`
- `ListScheduledJobsQuery`

```text
GET   /api/scheduler/jobs
POST  /api/scheduler/jobs
PATCH /api/scheduler/jobs/{id}/status
POST  /api/scheduler/jobs/{id}/run
```

## API 调用量

API 调用量是独立查询模型，不进入业务写模型。网关或事件消费器写入按租户、日期、接口、状态和延迟聚合的统计表，控制台通过查询视图读取。

```text
GET /api/system/api-usage?range=7d
```

查询返回 `totalRequests`、`successRate`、`averageLatencyMs`、`quotaLimit` 和按日期聚合的 `points`。

## 事务和一致性

- 授权关系变更在当前租户数据库事务中完成。
- 文件元数据、删除任务和 Outbox 行在同一数据库事务内提交。Outbox Relay 只处理已提交记录，对象删除由 Worker 最终一致地完成，死信记录保留失败原因和重试次数。
- 调度任务状态变更与执行记录在同一任务聚合边界内保存，执行结果通过事件更新查询视图。
- API 调用量采用异步聚合，控制台显示统计延迟时间和最后更新时间。

## 安全约束

- 所有 ID 查询必须校验 `TenantContext` 归属。
- 平台管理员跨租户读取必须显式提交目标租户标识并记录审计日志。
- MinIO access key、secret key 和 bucket 策略只从环境变量或密钥管理系统读取。
- 文件下载使用短期预签名 URL，禁止把永久对象 URL 返回给前端。
- 代码生成器使用模板和表名白名单，禁止执行用户提交的 SQL。
- 调度器使用处理器白名单，禁止任意表达式执行。
