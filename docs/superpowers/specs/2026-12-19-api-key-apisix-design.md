# Ravel API-Key 与 APISIX 授权设计

日期：2026-12-19
状态：待用户批准设计
范围：`ravel-system`、`ravel-apisix-starter`、数据库迁移、前端 API-Key 与 API 路由授权页面

## 1. 意图与成功标准

Ravel 需要提供面向企业客户的 API-Key 管理能力。Ravel 负责客户、租户、用户绑定、API 授权和审计，APISIX 负责 HMAC 验签以及路由级 ACL 拒绝。录入、编辑、删除、绑定、解绑、禁用、用户或租户状态变化以及 Secret 轮换都必须最终同步到 APISIX 的 Consumer 和 HMAC 凭证。

成功标准如下：

- API-Key 在租户内绑定正常用户后才有访问能力，未绑定、客户禁用、用户无效、租户无效或 API-Key 禁用时，APISIX 侧不能完成验签或不能通过 ACL。
- AppKey 对应 APISIX Consumer `username`，全局唯一且软删除后不可复用。
- Secret 明文只在创建或轮换的响应中返回一次，数据库保存 AES-GCM 密文，日志、查询视图和授权缓存均不包含明文。
- API-Key 与 API 路由授权关系在 PostgreSQL 中事务提交后写入 Outbox，Relay 异步校准多个 APISIX Admin API 目标，失败自动重试并进入死信。
- 每条受保护 API 路由均启用 `hmac-auth` 和 `acl`。未授权 AppKey 由 APISIX 直接返回拒绝响应。
- API 路由可以从受白名单约束的 OpenAPI 来源同步，重复同步采用幂等校准，不产生重复路由。
- Adapter、Application、Domain、Infrastructure 维持 COLA 四层边界，领域层不依赖 MyBatis-Plus、HTTP 客户端、Redis 或 APISIX SDK。

## 2. 非目标与反目标

本次不把 APISIX Admin API 调用放进业务事务，也不通过当前不稳定的 APISIX Ingress Controller CRD 管理 Consumer 生命周期。本次不把 APISIX Admin 密钥写入数据库或前端，也不让 API-Key 查询接口返回 Secret 明文。本次不让平台管理员通过 API-Key 作为调用方绕过租户和审计规则。

当前本地 APISIX 集群的 Ingress Controller 有 CrashLoopBackOff 副本，但 APISIX 数据面三副本和 Admin API 正常。设计直接使用 Admin API 防腐层，因此不依赖 Ingress Controller。

## 3. 约束与已确认决策

- 技术栈沿用 JDK 21、Spring Boot 4.1.4、Spring Cloud Alibaba、PostgreSQL、MyBatis-Plus 3.5.17。
- 采用方案 A，新增 `ravel-apisix-starter`，业务域保留在 `ravel-system`，使用 Outbox 异步同步 APISIX。
- APISIX Admin API 使用 `X-API-KEY`，地址和密钥由 Spring 配置或 Kubernetes Secret 注入。当前集群通过 `apisix-admin` Service 的 9180 端口提供 Admin API，宿主机开发使用 port-forward。
- APISIX 3.21 的 `acl` 插件按 Consumer 标签授权。每个 Consumer 的 `ravel_api_routes` 标签保存已授权的全局路由编码，值采用 JSON 数组字符串。每条 APISIX Route 的 ACL 使用 `allow_labels: {"ravel_api_routes": ["<route-code>"]}`，空授权路由使用不可匹配的 `__ravel_none__` 哨兵值，确保失败关闭。
- 每条受保护路由启用 `hmac-auth` 和 `acl`。HMAC 使用 `hmac-sha256`，凭证的 `key_id` 使用 AppKey，Secret 只在同步请求的内存对象中出现。
- 当前只配置多个 APISIX Admin 目标，不在本阶段增加网关目标管理页面。所有目标都必须完成同一版本的 Consumer 和 Route 校准，任一目标失败都会保留 Outbox 重试状态。
- 租户只有处于有效业务状态时才允许 API-Key 访问。套餐宽限期可由租户策略决定普通 UI 的只读能力，API-Key 外部调用默认失败关闭，避免过期租户继续访问开放接口。

## 4. 备选方案与选择

### 方案 A，已选择

新增 `ravel-apisix-starter` 作为 APISIX 防腐层。API-Key Command 先执行业务聚合规则并提交写模型和 Outbox，Relay 再把当前有效状态投影到所有 APISIX 目标。API 路由目录和授权关系采用独立写模型，查询使用 View 和 Query Repository。

优点是事务边界清晰，APISIX 暂时不可用不会阻塞业务提交，支持多 Admin 目标、重试、死信、幂等和事件补偿。

### 方案 B

在 Application Service 中同步调用 APISIX。实现较少，但数据库事务和远程调用耦合，网关短暂不可用会影响录入、绑定和权限调整，不采用。

### 方案 C

完全使用 APISIX Ingress Controller CRD。Consumer/HMAC 生命周期仍需要 Admin API 或自定义 CRD，且当前 Ingress Controller 状态不稳定，不采用。

## 5. 领域模型与聚合边界

### 5.1 API-Key 聚合

聚合根：`ApiKeyBinding`

值对象：

- `ApiKeyId`
- `TenantId`
- `AppKey`
- `CustomerIdentity`，包含客户编码、名称、类型和联系信息
- `EncryptedApiSecret`，格式为 `AK:<key-version>:<base64url-aes-gcm-ciphertext>`
- `UserBinding`，包含绑定用户 ID、绑定状态、绑定时间和操作人
- `ApiKeyLifecycleStatus`，启用、禁用、软删除
- `ApiKeyVersion`

聚合行为：

- `create` 校验租户归属、客户编码、AppKey 格式、客户与租户唯一性并生成 `ApiKeyCreated`。
- `editProfile` 只修改客户资料和备注，AppKey、租户归属不可修改。
- `bindToUser` 只允许同租户且有效用户，绑定前由领域策略确认租户、用户和客户均可用，生成 `ApiKeyBound`。
- `unbind` 清除用户绑定并生成 `ApiKeyUnbound`。
- `enable` 和 `disable` 生成状态事件。禁用事件要求 APISIX Consumer 删除或进入不可验签状态。
- `rotateSecret` 递增版本并生成 `ApiKeySecretRotated`，明文由 Application 层只返回一次，聚合只持有受保护值。
- `softDelete` 仅允许已解绑记录，设置删除标识和禁用状态，生成 `ApiKeyDeleted`。AppKey 不复用。

聚合不直接加载用户、租户和 APISIX。它依赖 `ApiKeyOwnershipPolicy`、`UserValidityPolicy`、`TenantAccessPolicy` 等领域端口，由 Application 编排查询并把验证结果传给聚合。

### 5.2 API 路由聚合

聚合根：`ApiRoute`

值对象：`ApiRouteId`、`RouteCode`、`HttpMethod`、`UriPattern`、`UpstreamReference`、`OpenApiOperationId`、`RouteVersion`。

聚合行为：

- `registerFromOpenApi` 根据经过安全校验的 OpenAPI 操作创建或更新路由。
- `enableAcl` 使路由必须配置 `hmac-auth` 和 `acl`。
- `disable` 只允许平台管理员操作，并使路由从网关撤销或进入禁用状态。
- `reconcile` 生成当前期望版本，供 Outbox Relay 进行幂等校准。

路由聚合是全局配置聚合，不带租户归属。租户范围体现在 `ApiKeyRouteGrant` 授权关系中。RouteCode 全局唯一，禁止从 OpenAPI 文档中的任意字段直接拼接 APISIX 资源 ID。

### 5.3 API-Key 路由授权聚合

聚合根：`ApiKeyRouteGrantSet`，聚合 ID 为 API-Key ID，内部包含该 AppKey 的路由授权集合。

行为：

- `grant` 增加全局路由授权，校验 API-Key 和路由均存在且 API-Key 所属租户有效。
- `revoke` 删除授权关系。
- `replaceAll` 使用版本号条件更新整组授权，避免前端并发编辑覆盖。
- `reconcile` 生成 Consumer 标签期望值和路由 ACL 校准事件。

授权集合不把所有路由实体嵌入 API-Key 聚合，防止租户路由数量过大导致聚合边界膨胀。

### 5.4 领域事件

事件统一使用版本化 JSON 信封写入 `ravel_outbox_event`，事件处理器读取最新聚合状态并以 `desiredVersion` 做幂等判断。

- `ApiKeyCreated`
- `ApiKeyProfileUpdated`
- `ApiKeyBound`
- `ApiKeyUnbound`
- `ApiKeyEnabled`
- `ApiKeyDisabled`
- `ApiKeySecretRotated`
- `ApiKeyDeleted`
- `ApiKeyRouteGrantsReplaced`
- `ApiRouteRegistered`
- `ApiRouteReconcileRequested`
- `ApiRouteDisabled`
- `ApiKeyGatewaySyncRequested`
- `ApiKeyGatewaySyncFailed`
- `ApiKeyGatewaySyncDeadLettered`

用户、租户、客户状态变化也要发布 `ApiKeyGatewaySyncRequested`，由同步处理器重新计算有效访问，不依赖事件发生时的旧快照。

## 6. CQRS 设计

### 写模型

Adapter 接收 DTO 并执行 JSR 380 校验，转换成独立 Command。Application 通过端口加载聚合、加载租户和用户有效性快照、调用领域行为，在一个本地 PostgreSQL 事务中保存聚合和 Outbox。Application 不实现 AppKey 可访问判断，也不组装 APISIX JSON。

### 读模型

Query 直接调用 `ApiKeyQueryRepository`、`ApiRouteQueryRepository` 和 `ApiKeyAuthorizationQueryRepository`，返回不含 Secret 的 View。列表包含绑定状态、有效性原因、授权路由数量、最近网关同步状态、重试次数和死信标识。平台管理员可跨租户读取，普通租户管理员只能读取当前 TenantContext 的数据。

### 网关投影

`ravel-apisix-starter` 提供 `ApisixGatewayClient` 和请求 DTO，业务模块只依赖 `ApisixGatewayPort`。Relay 处理 Outbox 事件后计算当前期望状态：

1. API-Key 有效时，对每个目标 `PUT /apisix/admin/consumers/{appKey}`，写入 `username`、`hmac-auth` 的 `key_id`/`secret_key` 和 `ravel_api_routes` 标签。
2. API-Key 无效时，对每个目标 `DELETE /apisix/admin/consumers/{appKey}`，使验签直接失败。
3. 路由同步时，对每个目标 `PUT /apisix/admin/routes/{routeId}`，写入 URI、方法、上游和 `hmac-auth`、`acl` 插件。
4. 所有请求使用目标级超时、指数退避、幂等 PUT/DELETE 和脱敏日志。
5. 多目标全部成功才标记事件完成。部分成功保存每个目标的结果，下一次补偿只重试失败目标。

## 7. Command、Query 与接口契约

### Commands

- `CreateApiKeyCommand`
- `UpdateApiKeyProfileCommand`
- `BindApiKeyUserCommand`
- `UnbindApiKeyUserCommand`
- `EnableApiKeyCommand`
- `DisableApiKeyCommand`
- `RotateApiKeySecretCommand`
- `DeleteApiKeyCommand`
- `ReplaceApiKeyRouteGrantsCommand`
- `RegisterApiRouteCommand`
- `DisableApiRouteCommand`
- `SyncApiRoutesCommand`
- `RetryApiKeyGatewaySyncCommand`
- `ReplayApiKeyGatewayDeadLetterCommand`

### Queries

- `ListApiKeysQuery`
- `GetApiKeyDetailQuery`
- `ListApiKeyAuthorizedRoutesQuery`
- `ListApiRoutesQuery`
- `GetApiRouteSyncStatusQuery`
- `ListApiGatewaySyncFailuresQuery`

### HTTP API

基础路径为 `/api/system`，所有写接口要求权限标识并使用当前租户上下文。平台管理员可跨租户读取，但修改仍需明确 `tenantId` 且记录审计。

- `GET /api-keys`
- `POST /api-keys`
- `GET /api-keys/{id}`
- `PUT /api-keys/{id}`
- `POST /api-keys/{id}/bind`
- `POST /api-keys/{id}/unbind`
- `POST /api-keys/{id}/enable`
- `POST /api-keys/{id}/disable`
- `POST /api-keys/{id}/rotate-secret`
- `DELETE /api-keys/{id}`
- `GET /api-keys/{id}/routes`
- `PUT /api-keys/{id}/routes`
- `GET /api-routes`
- `POST /api-routes`
- `POST /api-routes/sync`
- `GET /api-routes/{id}/sync-status`
- `GET /api-gateway-sync/failures`
- `POST /api-gateway-sync/failures/{id}/retry`

创建和轮换成功响应包含一次性字段 `plainSecret` 和 `secretVisibleOnce=true`。其他响应只返回 `secretConfigured=true`，绝不返回密文或明文。

### 前端页面

新增 API-Key 页面，主列表展示 AppKey、客户、租户、绑定用户、状态、授权路由数、网关同步状态和最近错误。创建与编辑使用分步抽屉，Secret 只在创建或轮换完成页展示一次。授权抽屉使用可搜索的 API 路由树或分组表格，保存时显示版本冲突和网关同步状态。页面提供 API 路由同步面板，展示 OpenAPI 来源、发现数量、创建数量、校准数量、跳过数量、失败数量和死信入口。

## 8. 数据库设计

保留用户提供的 `apisix_ak_custom_binds` 表和约束。新增迁移建议为 `V14__apisix_api_key_and_route.sql`，包含：

### `ravel_api_route_catalog`

- `id BIGINT` 主键
- `route_code VARCHAR(128)` 全局唯一，使用安全字符集
- `openapi_source_code VARCHAR(128)`
- `operation_id VARCHAR(256)`
- `http_method VARCHAR(16)`
- `uri_pattern VARCHAR(512)`
- `service_name VARCHAR(128)`
- `upstream_url VARCHAR(1024)` 或受白名单约束的服务引用
- `auth_required BOOLEAN NOT NULL DEFAULT TRUE`
- `acl_enabled BOOLEAN NOT NULL DEFAULT TRUE`
- `status VARCHAR(16)`
- `route_version BIGINT NOT NULL DEFAULT 0`
- `last_sync_status VARCHAR(32)`、`last_sync_error TEXT`、`last_synced_at TIMESTAMPTZ`
- `del_flag CHAR(1)`、审计字段

### `ravel_api_key_route_grant`

- `id BIGINT` 主键
- `tenant_id VARCHAR(64)`
- `api_key_id BIGINT REFERENCES apisix_ak_custom_binds(id)`
- `route_id BIGINT REFERENCES ravel_api_route_catalog(id)`
- `status VARCHAR(16)`
- `grant_version BIGINT NOT NULL DEFAULT 0`
- 审计字段和软删除字段
- 唯一约束 `(tenant_id, api_key_id, route_id)`，只允许同租户授权

### `ravel_openapi_source`

- `source_code VARCHAR(128)` 全局唯一
- `display_name VARCHAR(256)`
- `document_url VARCHAR(1024)` 或受控文件引用
- `service_name VARCHAR(128)`
- `allowed_host VARCHAR(255)`
- `enabled BOOLEAN`
- `document_checksum VARCHAR(128)`
- `last_sync_status VARCHAR(32)`、`last_sync_error TEXT`、`last_synced_at TIMESTAMPTZ`
- 审计字段

OpenAPI 来源只允许来自配置白名单的 HTTPS 地址或受控本地文件。禁止把用户提交的 URL 直接用于服务端请求，禁止把原始 SQL 片段写入 APISIX 路由。

### `ravel_api_gateway_sync_attempt`

- `id UUID` 主键
- `outbox_event_id VARCHAR(36)`
- `target_code VARCHAR(128)`
- `resource_type VARCHAR(32)`、`resource_id VARCHAR(128)`
- `desired_version BIGINT`
- `status VARCHAR(32)`、`attempt_count INTEGER`
- `last_error TEXT`、`next_retry_at TIMESTAMPTZ`、`completed_at TIMESTAMPTZ`
- 唯一约束 `(outbox_event_id, target_code, resource_type, resource_id)`

该表用于展示多目标同步结果和死信处理，不保存 APISIX Admin Key 或 HMAC Secret。

## 9. COLA 包规划

### 新增 starter

`ravel-starters/ravel-apisix-starter`

- `com.ravel.apisix.adapter`，APISIX HTTP/JSON 防腐适配器
- `com.ravel.apisix.config`，`RavelApisixProperties` 和客户端 Bean
- `com.ravel.apisix.port`，`ApisixGatewayPort`、`ApisixRoutePort`、`ApisixConsumerPort`
- `com.ravel.apisix.client`，Admin API 请求/响应 DTO 和 WebClient 实现
- `com.ravel.apisix.support`，超时、错误分类、脱敏日志和重试策略

### `ravel-system`

- `com.ravel.system.adapter.apiKey`，Controller、Request DTO、Response DTO、异常翻译
- `com.ravel.system.application.apikey.command`，所有 Command
- `com.ravel.system.application.apikey.query`，所有 Query、View、Query Repository 接口
- `com.ravel.system.application.apikey`，`ApiKeyApplicationService`、`ApiKeyAuthorizationApplicationService`、`ApiRouteApplicationService`
- `com.ravel.system.domain.apikey.model`，聚合根、实体和值对象
- `com.ravel.system.domain.apikey.event`，领域事件
- `com.ravel.system.domain.apikey.port`，仓储、策略、Secret 保护和事件端口
- `com.ravel.system.infrastructure.apikey.persistence`，MyBatis-Plus PO、Mapper、仓储实现
- `com.ravel.system.infrastructure.apikey.query`，SQL View 查询实现
- `com.ravel.system.infrastructure.apikey.gateway`，Outbox 处理器、同步状态和失败补偿
- `com.ravel.system.infrastructure.apikey.openapi`，OpenAPI 解析、防 SSRF 校验和来源适配器

领域包不得引入 `com.baomidou`、`org.springframework.web.reactive` 或 APISIX DTO。

## 10. 事务、一致性和失败处理

本地写操作的事务边界是“聚合写模型 + Outbox 事件 + 同步状态初始化”。APISIX 远程调用不在本地事务内。Relay 先 claim Outbox，再按目标调用 Admin API。成功写入目标同步记录并标记事件完成。HTTP 408、429、5xx、连接异常进入指数退避。4xx 参数错误进入死信并停止盲目重试，管理员修正路由或凭证后可手动重放。

事件处理必须带租户 ID，但平台级 API 路由事件的租户 ID 为空。Relay 进入线程池前复制 TenantContext，处理结束后清理，避免异步线程泄露租户上下文。事件处理器必须重新读取当前数据库状态，旧事件不能把新状态回滚到 APISIX。

API-Key 删除、解绑、用户禁用、租户暂停和租户删除都采用失败关闭策略。若删除 Consumer 的请求失败，UI 显示“撤销待同步”，不显示“已生效”。生产环境应配置告警，死信未清零时禁止将授权状态标为已同步。

## 11. 测试重点与验收标准

### 领域单元测试

- 同租户用户绑定成功，跨租户用户绑定失败。
- 未绑定、客户禁用、用户禁用、租户暂停、租户软删除时 `effectiveAccess=false`。
- AppKey 格式非法、重复或尝试修改租户归属时被拒绝。
- 删除前未解绑被拒绝，删除后 AppKey 不复用。
- Secret 轮换递增版本，旧 Secret 不再用于新的同步请求。
- 授权集合替换具有版本冲突保护。

### 应用层测试

- 写入与 Outbox 在同一事务中提交，任一失败全部回滚。
- 创建和轮换只返回一次明文，查询和异常日志无 Secret。
- 平台管理员可跨租户查询，普通管理员越权被拒绝。
- 用户、租户和客户状态事件会触发当前状态重算。

### starter 契约测试

- 校验 Admin API `X-API-KEY`、Consumer PUT/DELETE、Route PUT 的路径和 JSON。
- Consumer 标签使用 `ravel_api_routes` JSON 数组字符串。
- Route ACL 使用 `allow_labels`，无授权时使用 `__ravel_none__`。
- 多目标部分失败只重试失败目标，成功目标不重复变更。
- HMAC Secret、Admin Key、响应体敏感字段均不出现在日志。

### MockMvc 集成测试

- 创建 API-Key 后可查询列表但看不到 Secret。
- 绑定同租户有效用户后产生 Consumer 同步事件。
- 解绑或禁用后产生删除 Consumer 事件。
- 未授权 API 路由返回 ACL 拒绝，授权后才允许进入上游。该测试使用 Mock APISIX Admin API 和本地测试路由，不依赖外部集群。
- 平台管理员跨租户读取成功，普通租户管理员读取其他租户失败。
- OpenAPI 同步重复执行保持同一 RouteCode 和 APISIX route ID。
- Outbox 重试到上限后进入 DEAD，手动重放后可以恢复。

验收以“本地 PostgreSQL + Mock APISIX Admin API + Testcontainers 或测试数据库”完成。APISIX 真实集群另做冒烟验证，确认 Consumer、HMAC 和 ACL 在 9080 数据面生效。

## 12. 风险清单

- APISIX Admin API 采用最终一致传播，数据库显示已提交不代表数据面已经立即刷新。UI 必须展示同步状态。
- HMAC Secret 同时短暂存在 Ravel 进程和 APISIX Admin 请求体中，需要限制日志、堆转储和调试代理暴露。
- Consumer 标签长度和数量受 APISIX 配置以及 etcd 对象大小约束，需对每个 AppKey 的授权路由数量设置套餐配额并在领域层拒绝超限。
- OpenAPI 来源可能引入 SSRF、恶意路径和超大文档。必须做域名白名单、HTTPS、大小限制、超时、路径字符校验和解析深度限制。
- 多目标同步存在部分成功，不能用单个布尔值掩盖目标级失败。
- 空 ACL 配置可能导致路由公开，必须始终写入 `allow_labels` 和不可匹配哨兵。
- 现有 Outbox Relay 是通用轮询器，API-Key 事件处理器需要保证幂等和事件类型路由，不能把远程调用逻辑塞入通用 Relay。
- 租户上下文异步传播失败可能造成跨租户查询或错误审计，线程池必须使用装饰器并在 finally 中清理。
- 聚合边界过大、一次性加载全部授权路由会造成锁范围和内存压力，授权关系采用独立集合并使用版本控制。
- 远程调用不在数据库事务中，重试期间用户可能看到“待同步”。任何提示“已授权”必须以 APISIX 目标全部成功为条件。

## 13. 待实现者决定的细节

以下细节不改变领域边界，由实现阶段依据当前仓库约定决定：HTTP 客户端选择 WebClient 或 JDK HttpClient、Outbox 处理器注册方式、分页字段命名、Flyway 索引命名、前端组件库的具体选择、Mock APISIX 的测试服务器实现。

本设计需要用户批准后，才能进入实现计划和源码开发。

## 14. 用户确认与独立检查后的设计修订

用户已确认以下事项：

- `apisix_ak_custom_binds` 尚未部署或可以按新迁移创建。本次 V14 迁移将按用户提供的完整 DDL 创建它，不做历史数据兼容分支。
- AES-GCM KEK 从 Kubernetes Secret 或环境变量 `RAVEL_API_KEY_KEK` 注入，并支持 `RAVEL_API_KEY_KEK_VERSION`。密文格式保留 `AK:<key-version>:<base64url(iv+ciphertext+tag)>`。没有对应版本 KEK 时只允许查询元数据，禁止轮换或同步，避免错误解密。
- `apisix_ak_custom_binds` 直接作为客户绑定聚合的持久化表，`status=1` 表示客户绑定可用，`status=0` 表示客户禁用。客户身份使用表内快照字段，不新增独立客户表。
- OpenAPI `servers` 作为路由上游来源，只有配置白名单中的 HTTPS 域名和端口可以被投影到 APISIX。禁止客户端在同步请求中直接指定未白名单的上游。

独立检查提出的其他问题由实现阶段采用以下明确规则解决：

- 审计使用新增的 append-only `ravel_audit_event` 表。记录 tenant、操作者、动作、资源、结果、目标和脱敏后的错误摘要，Secret 永不落库。默认保留 365 天，保留期通过配置覆盖。审计写入与本地聚合事务同提交，网关目标调用只追加同步结果审计。
- API-Key 权限标识使用 `api-key:read`、`api-key:create`、`api-key:update`、`api-key:bind`、`api-key:rotate`、`api-key:delete`、`api-key:authorize`、`api-route:read`、`api-route:sync` 和 `api-gateway-sync:manage`。平台管理员拥有跨租户读权限，租户管理员的写入始终受 TenantContext 限制。平台管理员跨租户写操作必须显式携带 `tenantId`，并在 Adapter 通过权限和租户存在性校验。
- 路由授权数量使用现有套餐 `quota_json` 新增 `apiKeyRoutes` 配额。Starter 默认 50，Growth 默认 500，未配置时默认 0。平台管理员不能绕过租户套餐配额，只有套餐管理流程能提升限额。超限错误编码为 `API_KEY_ROUTE_QUOTA_EXCEEDED`。
- `ravel_openapi_source` 由平台管理员通过 CRUD 接口维护，敏感访问凭证引用 Kubernetes Secret，不保存明文。同步接口使用 `sourceCode`，支持单来源同步和平台管理员全量同步。
- OpenAPI 重同步时，消失的 operation 标记为 `STALE`，撤销其所有 grant，并删除对应 APISIX Route。RouteCode 优先使用稳定的 `operationId`，没有 operationId 时使用规范化的 `METHOD + path` 哈希。路径或方法变更被视为旧路由失效和新路由注册，不能复用旧授权。
- APISIX upstream 从 OpenAPI `servers` 解析，必须匹配 `ravel.apisix.openapi.allowed-upstreams` 的 host、port 和 scheme。解析结果写入 Route 的 upstream，禁止代理到环回地址、链路本地地址、私网地址和 metadata 地址，除非显式配置开发环境例外。
- 通用 `OutboxRelay` 只负责 claim、派发和本地事件状态。APISIX 同步处理器在 transport 内维护 `ravel_api_gateway_sync_attempt` 的目标级状态，只有全部目标成功才返回成功。部分失败返回可重试异常，达到上限后由 Outbox 标记 DEAD，并保留目标级失败详情。
- 同一 API-Key 的同步版本使用数据库聚合版本和授权集合版本的最大值形成 `desiredVersion`。处理器每次读取当前数据库状态，若事件版本小于当前版本则只执行当前状态校准，禁止旧事件回滚新 Secret 或授权。路由变更通过查询反向索引找到受影响 API-Key，写入新的 `ApiKeyGatewaySyncRequested`。
- 用户有效状态只认 `ACTIVE`。用户禁用或软删除命令必须在同一事务内写入 API-Key 同步请求。租户状态只认 `ACTIVE`，暂停、删除和失效套餐均触发所有相关 Consumer 的删除同步。
- API 路由不允许公开模式。`auth_required` 和 `acl_enabled` 在领域层固定为 `true`，保留字段用于查询兼容和未来策略扩展，Adapter 不接受关闭请求。禁用路由会删除 APISIX Route、撤销所有 grants 并保留 `DISABLED` 目录记录。
- route disable、死信重放和 OpenAPI source CRUD 均提供 HTTP 接口。死信重放只允许 `api-gateway-sync:manage`，OpenAPI source 管理使用 `api-route:sync`，前端同步面板提供失败重试和重放入口。

以上修订不改变已选择的方案 A，但把迁移、权限、密钥、同步和路由身份规则固定下来。设计批准后进入实现计划。
