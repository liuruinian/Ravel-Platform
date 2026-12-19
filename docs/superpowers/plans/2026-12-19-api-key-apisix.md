# Ravel API-Key 与 APISIX 授权实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans or superpowers:subagent-driven-development to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 Ravel 微服务形态中实现 API-Key 生命周期、租户内用户绑定、API 路由授权和 OpenAPI 同步，并通过 Outbox 可靠地维护 APISIX 3.21 Consumer、HMAC 凭证和 ACL。

**Architecture:** `ravel-system` 持有 API-Key、API 路由和授权关系的 COLA + DDD + CQRS 业务模型。新增 `ravel-apisix-starter` 作为 APISIX Admin API 防腐层，业务事务只提交 PostgreSQL 写模型和 Outbox，独立同步处理器在事务提交后按多个 Admin 目标幂等校准网关。前端新增 API-Key、授权、路由同步和死信状态页面。

**Tech Stack:** JDK 21、Spring Boot 4.1.4、Spring Cloud Alibaba、PostgreSQL、Flyway 11.7.2、MyBatis-Plus 3.5.17、Spring WebFlux WebClient、Vue 3、TypeScript、现有 Ravel UI 组件与路由体系。

**Spec:** `docs/superpowers/specs/2026-12-19-api-key-apisix-design.md`

## Global Constraints

- 领域层不得依赖 MyBatis-Plus、Spring Web、WebClient、Redis、APISIX DTO 或数据库 PO。
- 写操作必须遵循 Command → Application → 领域聚合 → Outbox，读操作必须通过独立 Query Repository 和 View。
- `apisix_ak_custom_binds` 使用用户提供的完整 DDL，`app_key` 全局唯一且软删除后不可复用。
- `secret_key` 只存 `AK:<key-version>:<base64url(iv+ciphertext+tag)>`，KEK 从 `RAVEL_API_KEY_KEK` 或 Kubernetes Secret 注入，明文只在创建和轮换响应出现一次。
- 用户有效状态只认 `ACTIVE`，租户有效状态只认 `ACTIVE`，API-Key 未绑定、客户禁用、用户无效或租户无效必须失败关闭。
- APISIX 3.21 ACL 使用 Consumer `ravel_api_routes` 标签和 Route `allow_labels`，空授权使用 `__ravel_none__` 哨兵。
- APISIX Admin Key、HMAC Secret、OpenAPI 私有凭证不得写入 Git、数据库或日志。
- 每个 API-Key 的授权数量使用 `apiKeyRoutes` 配额，超过配额返回 `API_KEY_ROUTE_QUOTA_EXCEEDED`。
- 所有写接口加入权限标识，平台管理员可跨租户读取，普通租户管理员只能访问当前 TenantContext。
- API 路由只允许 HMAC + ACL，OpenAPI upstream 必须匹配配置白名单并拒绝 SSRF 地址。
- 每个任务完成后运行目标测试并单独提交，提交中不得夹带无关改动。

## Review Focus

- **Secret 泄露**：创建、轮换、异常和查询不能返回或记录明文。由任务 2 的加密单元测试和任务 4 的接口测试覆盖。
- **租户越权**：跨租户绑定、授权、写入和查询必须拒绝，平台管理员读取例外必须有审计。由任务 3 和任务 6 的 MockMvc 测试覆盖。
- **APISIX fail-open**：空授权路由必须带不可匹配 ACL，同步失败不能显示为已授权。由任务 4 的客户端契约测试和任务 5 的同步状态测试覆盖。
- **旧事件回滚新状态**：旧 Outbox 事件不能覆盖新 Secret 或新授权集合。由任务 5 的 desiredVersion 并发测试覆盖。
- **OpenAPI SSRF 与路由漂移**：未白名单 upstream、环回地址、私网地址和消失 operation 必须分别拒绝或标记失效。由任务 5 的解析测试覆盖。

## 文件结构与职责

- `ravel-starters/ravel-apisix-starter/pom.xml` 和 `src/main/java/com/ravel/apisix/**` 提供 APISIX Admin API 客户端、目标配置、错误分类和端口，不包含 Ravel 业务规则。
- `ravel-system/src/main/resources/db/migration/V14__apisix_api_key_and_route.sql` 创建 API-Key、路由、授权、OpenAPI 来源、网关同步尝试和审计表，并补充菜单、权限和套餐配额种子。
- `ravel-system/src/main/java/com/ravel/system/domain/apikey/**` 放置聚合、值对象、领域策略接口和领域事件。
- `ravel-system/src/main/java/com/ravel/system/application/apikey/**` 放置 Command、Query、View、Application Service 和领域端口编排。
- `ravel-system/src/main/java/com/ravel/system/infrastructure/apikey/**` 放置 MyBatis-Plus PO、Mapper、仓储实现、Outbox 处理器、OpenAPI 适配器和审计实现。
- `ravel-system/src/main/java/com/ravel/system/adapter/web/ApiKeyController.java` 与 `ApiRouteController.java` 只做 DTO 校验、转换和异常翻译。
- `ravel-fe/src/api/apiKey.ts`、`src/views/api-key/**`、`src/router/index.ts` 和 `src/layouts/AppShell.vue` 提供 API-Key、授权、路由同步和死信页面。

### Task 1: 数据库写模型与基础配置

**Files:**
- Create: `ravel-system/src/main/resources/db/migration/V14__apisix_api_key_and_route.sql`
- Create: `ravel-starters/ravel-apisix-starter/pom.xml`
- Modify: `pom.xml`
- Modify: `ravel-system/pom.xml`
- Modify: `ravel-system/src/main/resources/application.yml`
- Test: `ravel-system/src/test/resources/db/api-key-fixtures.sql`

**Interfaces:**
- Produces tables `apisix_ak_custom_binds`, `ravel_api_route_catalog`, `ravel_api_key_route_grant`, `ravel_openapi_source`, `ravel_api_gateway_sync_attempt` and `ravel_audit_event`.
- Produces configuration prefix `ravel.apisix` and `RAVEL_API_KEY_KEK`/`RAVEL_API_KEY_KEK_VERSION` bindings for later tasks.

- [ ] **Step 1: Write the failing migration verification test**

Create a Flyway/Testcontainers test that migrates an empty PostgreSQL database and asserts all V14 tables, constraints, indexes, `apiKeyRoutes` package quota and API-Key permission/menu seeds exist. Assert the supplied `apisix_ak_custom_binds` checks for AppKey format, `AK:` secret prefix, binding consistency, soft-delete consistency and global AppKey uniqueness.

- [ ] **Step 2: Run the migration test to verify it fails**

Run `D:\apache-maven-3.9.16\bin\mvn.cmd -pl ravel-system -Dtest=ApiKeyMigrationTest test`.
Expected result: FAIL because V14 and the new schema objects do not exist.

- [ ] **Step 3: Implement V14 and module wiring**

Copy the user-provided `apisix_ak_custom_binds` DDL into V14, adding only the required foreign-key/index definitions for the new tables. Add `apiKeyRoutes` to Starter and Growth package JSON without overwriting existing quotas. Add permission seeds for `api-key:*`, `api-route:*` and `api-gateway-sync:*`. Add the new starter module to the parent modules and dependency management, and add it as a `ravel-system` dependency.

- [ ] **Step 4: Run the migration test to verify it passes**

Run the same Maven command. Expected result: PASS and Flyway reports V14 applied exactly once.

- [ ] **Step 5: Commit**

```bash
git add pom.xml ravel-system/pom.xml ravel-system/src/main/resources/application.yml ravel-system/src/main/resources/db/migration/V14__apisix_api_key_and_route.sql ravel-starters/ravel-apisix-starter/pom.xml ravel-system/src/test/resources/db/api-key-fixtures.sql
git commit -m "feat: add API key and APISIX persistence schema"
```

### Task 2: API-Key domain model and encryption port

**Files:**
- Create: `ravel-system/src/main/java/com/ravel/system/domain/apikey/model/ApiKeyBinding.java`
- Create: `ravel-system/src/main/java/com/ravel/system/domain/apikey/model/ApiKeyId.java`
- Create: `ravel-system/src/main/java/com/ravel/system/domain/apikey/model/AppKey.java`
- Create: `ravel-system/src/main/java/com/ravel/system/domain/apikey/model/CustomerIdentity.java`
- Create: `ravel-system/src/main/java/com/ravel/system/domain/apikey/model/EncryptedApiSecret.java`
- Create: `ravel-system/src/main/java/com/ravel/system/domain/apikey/model/UserBinding.java`
- Create: `ravel-system/src/main/java/com/ravel/system/domain/apikey/model/ApiKeyLifecycleStatus.java`
- Create: `ravel-system/src/main/java/com/ravel/system/domain/apikey/event/*.java`
- Create: `ravel-system/src/main/java/com/ravel/system/domain/apikey/port/ApiKeySecretProtector.java`
- Create: `ravel-system/src/main/java/com/ravel/system/domain/apikey/port/ApiKeyOwnershipPolicy.java`
- Create: `ravel-system/src/main/java/com/ravel/system/domain/apikey/port/ApiKeyRepository.java`
- Create: `ravel-system/src/test/java/com/ravel/system/domain/apikey/ApiKeyBindingTest.java`
- Create: `ravel-system/src/test/java/com/ravel/system/domain/apikey/ApiKeySecretProtectorTest.java`

**Interfaces:**
- `ApiKeyBinding.create(ApiKeyCreationData data, Instant now): ApiKeyBinding`
- `ApiKeyBinding.bindToUser(UserBinding binding, OwnershipDecision decision, Instant now): DomainEvent`
- `ApiKeyBinding.unbind(String operator, Instant now): DomainEvent`
- `ApiKeyBinding.rotateSecret(EncryptedApiSecret secret, Instant now): DomainEvent`
- `ApiKeyBinding.disable(String reason, Instant now): DomainEvent`
- `ApiKeyBinding.softDelete(Instant now): DomainEvent`
- `ApiKeySecretProtector.encrypt(String plainSecret, String keyVersion): EncryptedApiSecret`
- `ApiKeySecretProtector.decrypt(EncryptedApiSecret encrypted): String`
- `ApiKeySecretProtector.generatePlainSecret(): PlainApiSecret`

- [ ] **Step 1: Write failing domain tests**

Cover creation validation, AppKey format, tenant immutability, same-tenant binding, rejection of cross-tenant or inactive user, unbind-before-delete, version increment on rotation, no secret in `toString`, and disabled/deleted effective access.

- [ ] **Step 2: Run tests to verify they fail**

Run `D:\apache-maven-3.9.16\bin\mvn.cmd -pl ravel-system -Dtest=ApiKeyBindingTest,ApiKeySecretProtectorTest test`.
Expected result: compilation failure because the domain model is absent.

- [ ] **Step 3: Implement the aggregates and AES-GCM adapter contract**

Keep domain objects immutable where practical, use static factories and builders, and emit immutable event records. Domain code receives `OwnershipDecision` and never queries infrastructure. Define the secret protector as a port only. The concrete AES-GCM implementation belongs to `ravel-system` infrastructure and uses `RAVEL_API_KEY_KEK` with a 12-byte random IV, authenticated tag, base64url encoding, and key-version prefix.

- [ ] **Step 4: Run tests to verify they pass**

Run the same Maven command. Expected result: PASS, including a test that decrypts a generated value with the configured key and rejects a wrong key version.

- [ ] **Step 5: Commit**

```bash
git add ravel-system/src/main/java/com/ravel/system/domain/apikey ravel-system/src/test/java/com/ravel/system/domain/apikey
git commit -m "feat: add API key domain aggregate and secret contract"
```

### Task 3: API-Key persistence, Commands, Queries and application services

**Files:**
- Create: `ravel-system/src/main/java/com/ravel/system/application/apikey/command/*.java`
- Create: `ravel-system/src/main/java/com/ravel/system/application/apikey/query/*.java`
- Create: `ravel-system/src/main/java/com/ravel/system/application/apikey/ApiKeyApplicationService.java`
- Create: `ravel-system/src/main/java/com/ravel/system/application/apikey/ApiKeyAuthorizationApplicationService.java`
- Create: `ravel-system/src/main/java/com/ravel/system/infrastructure/apikey/persistence/ApiKeyBindingPO.java`
- Create: `ravel-system/src/main/java/com/ravel/system/infrastructure/apikey/persistence/ApiKeyBindingMapper.java`
- Create: `ravel-system/src/main/java/com/ravel/system/infrastructure/apikey/persistence/ApiKeyRepositoryImpl.java`
- Create: `ravel-system/src/main/java/com/ravel/system/infrastructure/apikey/query/ApiKeyQueryRepositoryImpl.java`
- Create: `ravel-system/src/test/java/com/ravel/system/application/apikey/ApiKeyApplicationServiceTest.java`
- Create: `ravel-system/src/test/java/com/ravel/system/application/apikey/ApiKeyAuthorizationApplicationServiceTest.java`

**Interfaces:**
- `ApiKeyApplicationService.create(CreateApiKeyCommand): ApiKeyCreatedView`
- `ApiKeyApplicationService.update(UpdateApiKeyProfileCommand): ApiKeyView`
- `ApiKeyApplicationService.bind(BindApiKeyUserCommand): ApiKeyView`
- `ApiKeyApplicationService.unbind(UnbindApiKeyUserCommand): ApiKeyView`
- `ApiKeyApplicationService.rotateSecret(RotateApiKeySecretCommand): RotatedApiKeyView`
- `ApiKeyApplicationService.disable(DisableApiKeyCommand): ApiKeyView`
- `ApiKeyApplicationService.enable(EnableApiKeyCommand): ApiKeyView`
- `ApiKeyApplicationService.delete(DeleteApiKeyCommand): void`
- `ApiKeyQueryRepository.page(ListApiKeysQuery): PageResult<ApiKeyView>`
- `ApiKeyQueryRepository.findDetail(GetApiKeyDetailQuery): ApiKeyDetailView`
- `ApiKeyAuthorizationApplicationService.replace(ReplaceApiKeyRouteGrantsCommand): ApiKeyAuthorizationView`

- [ ] **Step 1: Write failing application and query tests**

Assert local write plus Outbox insertion is one transaction, queries never include `secretKey`, current TenantContext prevents cross-tenant access, platform admin read can specify tenant, and route grant replacement enforces `apiKeyRoutes` quota and optimistic version.

- [ ] **Step 2: Run tests to verify they fail**

Run `D:\apache-maven-3.9.16\bin\mvn.cmd -pl ravel-system -Dtest=ApiKeyApplicationServiceTest,ApiKeyAuthorizationApplicationServiceTest test`.
Expected result: compilation failure for absent Commands, repositories and services.

- [ ] **Step 3: Implement persistence and application orchestration**

Map PO fields only in infrastructure. Application services load current aggregate, call `ApiKeyOwnershipPolicy`, call aggregate behavior, save the aggregate, write versioned Outbox events and append audit events in one transaction. Query repositories use explicit tenant predicates and return View records with `syncStatus`, `authorizedRouteCount` and `effectiveAccessReason`.

- [ ] **Step 4: Run tests to verify they pass**

Run the same Maven command and the existing system unit tests. Expected result: PASS with no secret values in serialized views.

- [ ] **Step 5: Commit**

```bash
git add ravel-system/src/main/java/com/ravel/system/application/apikey ravel-system/src/main/java/com/ravel/system/infrastructure/apikey/persistence ravel-system/src/main/java/com/ravel/system/infrastructure/apikey/query ravel-system/src/test/java/com/ravel/system/application/apikey
git commit -m "feat: add API key CQRS application services"
```

### Task 4: `ravel-apisix-starter` Admin API anti-corruption layer

**Files:**
- Create: `ravel-starters/ravel-apisix-starter/src/main/java/com/ravel/apisix/config/RavelApisixProperties.java`
- Create: `ravel-starters/ravel-apisix-starter/src/main/java/com/ravel/apisix/port/ApisixConsumerPort.java`
- Create: `ravel-starters/ravel-apisix-starter/src/main/java/com/ravel/apisix/port/ApisixRoutePort.java`
- Create: `ravel-starters/ravel-apisix-starter/src/main/java/com/ravel/apisix/client/ApisixAdminApiClient.java`
- Create: `ravel-starters/ravel-apisix-starter/src/main/java/com/ravel/apisix/client/ApisixConsumerRequest.java`
- Create: `ravel-starters/ravel-apisix-starter/src/main/java/com/ravel/apisix/client/ApisixRouteRequest.java`
- Create: `ravel-starters/ravel-apisix-starter/src/main/java/com/ravel/apisix/support/ApisixRemoteException.java`
- Create: `ravel-starters/ravel-apisix-starter/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`
- Create: `ravel-starters/ravel-apisix-starter/src/test/java/com/ravel/apisix/ApisixAdminApiClientTest.java`

**Interfaces:**
- `ApisixConsumerPort.upsertConsumer(ApisixTarget target, ConsumerProjection projection): void`
- `ApisixConsumerPort.deleteConsumer(ApisixTarget target, String username): void`
- `ApisixRoutePort.upsertRoute(ApisixTarget target, RouteProjection projection): void`
- `ApisixRoutePort.deleteRoute(ApisixTarget target, String routeId): void`
- `RavelApisixProperties.targets(): List<ApisixTargetProperties>`

- [ ] **Step 1: Write failing HTTP contract tests**

Use MockWebServer or an equivalent local HTTP server to assert `X-API-KEY`, Consumer PUT/DELETE paths, Route PUT/DELETE paths, timeout behavior, redaction of `secret_key`, Consumer `ravel_api_routes` JSON tag and Route `hmac-auth` + `acl` `allow_labels` payload. Assert empty grants use `__ravel_none__`.

- [ ] **Step 2: Run tests to verify they fail**

Run `D:\apache-maven-3.9.16\bin\mvn.cmd -pl ravel-starters/ravel-apisix-starter test`.
Expected result: compilation failure because the starter classes are absent.

- [ ] **Step 3: Implement the starter**

Use WebClient with target-specific connect/read timeouts. Keep HTTP DTOs inside the starter. Use `PUT /apisix/admin/consumers/{username}` with `username`, `plugins.hmac-auth.key_id`, `plugins.hmac-auth.secret_key` and labels. Use `PUT /apisix/admin/routes/{routeId}` with route metadata, an upstream, `hmac-auth` and `acl`. Classify 408, 429, 5xx and connection failures as retryable. Classify schema and authentication 4xx as non-retryable dead-letter errors. Never log request bodies containing `secret_key`.

- [ ] **Step 4: Run tests to verify they pass**

Run the same Maven command. Expected result: PASS, including a request-body assertion that the plain Secret is sent only to the mock Admin API and never to logs.

- [ ] **Step 5: Commit**

```bash
git add ravel-starters/ravel-apisix-starter pom.xml ravel-system/pom.xml
git commit -m "feat: add APISIX Admin API starter"
```

### Task 5: Outbox APISIX projection, multi-target retry and event hooks

**Files:**
- Create: `ravel-system/src/main/java/com/ravel/system/infrastructure/apikey/gateway/ApiKeyGatewayProjectionHandler.java`
- Create: `ravel-system/src/main/java/com/ravel/system/infrastructure/apikey/gateway/ApiRouteGatewayProjectionHandler.java`
- Create: `ravel-system/src/main/java/com/ravel/system/infrastructure/apikey/gateway/GatewaySyncAttemptMapper.java`
- Create: `ravel-system/src/main/java/com/ravel/system/infrastructure/apikey/gateway/GatewaySyncQueryRepository.java`
- Modify: `ravel-system/src/main/java/com/ravel/system/infrastructure/event/SpringApplicationEventOutboxTransport.java`
- Modify: `ravel-system/src/main/java/com/ravel/system/infrastructure/event/OutboxRelay.java`
- Modify: `ravel-system/src/main/java/com/ravel/system/application/rbac/user/UserApplicationService.java`
- Modify: `ravel-system/src/main/java/com/ravel/system/application/tenant/TenantApplicationService.java`
- Create: `ravel-system/src/test/java/com/ravel/system/infrastructure/apikey/gateway/ApiKeyGatewayProjectionHandlerTest.java`
- Create: `ravel-system/src/test/java/com/ravel/system/infrastructure/event/OutboxApiKeyDeliveryTest.java`

**Interfaces:**
- `ApiKeyGatewayProjectionHandler.handle(ApiKeyGatewaySyncRequested): GatewayProjectionResult`
- `ApiRouteGatewayProjectionHandler.handle(ApiRouteReconcileRequested): GatewayProjectionResult`
- `GatewaySyncQueryRepository.listFailures(GatewaySyncFailureQuery): PageResult<GatewaySyncFailureView>`
- `GatewaySyncQueryRepository.retry(String failureId): void`
- `GatewaySyncQueryRepository.replayDeadLetter(String failureId): void`

- [ ] **Step 1: Write failing projection and retry tests**

Assert create/bind/enable produces Consumer PUT, unbind/disable/delete/user-inactive/tenant-inactive produces Consumer DELETE, rotation sends only the current Secret, route grants update Consumer labels, route synchronization writes ACL, partial target failure retries only failed targets, max attempts enters DEAD, and old desiredVersion cannot overwrite current state.

- [ ] **Step 2: Run tests to verify they fail**

Run `D:\apache-maven-3.9.16\bin\mvn.cmd -pl ravel-system -Dtest=ApiKeyGatewayProjectionHandlerTest,OutboxApiKeyDeliveryTest test`.
Expected result: FAIL because projection handlers and target-level retry logic are absent.

- [ ] **Step 3: Implement projection handlers and lifecycle hooks**

Keep the generic Relay responsible for claiming and dispatching. Register event-specific handlers through the existing transport. Each handler reloads current state, computes `effectiveAccess`, persists per-target attempts, calls the starter ports and reports retryable or terminal errors. Add sync requests in the same transactions that change user status, tenant status or API-Key grants. Ensure TenantContext is copied into async execution and cleared in `finally`.

- [ ] **Step 4: Run tests to verify they pass**

Run the same Maven command plus all existing outbox tests. Expected result: PASS with DEAD records containing target-specific error summaries and no sensitive material.

- [ ] **Step 5: Commit**

```bash
git add ravel-system/src/main/java/com/ravel/system/infrastructure/apikey/gateway ravel-system/src/main/java/com/ravel/system/infrastructure/event ravel-system/src/main/java/com/ravel/system/application/rbac/user ravel-system/src/main/java/com/ravel/system/application/tenant ravel-system/src/test/java/com/ravel/system/infrastructure/apikey/gateway ravel-system/src/test/java/com/ravel/system/infrastructure/event
git commit -m "feat: synchronize API keys and ACLs through outbox"
```

### Task 6: OpenAPI route catalog and API adapters

**Files:**
- Create: `ravel-system/src/main/java/com/ravel/system/domain/apiroute/**`
- Create: `ravel-system/src/main/java/com/ravel/system/application/apiroute/command/*.java`
- Create: `ravel-system/src/main/java/com/ravel/system/application/apiroute/query/*.java`
- Create: `ravel-system/src/main/java/com/ravel/system/application/apiroute/ApiRouteApplicationService.java`
- Create: `ravel-system/src/main/java/com/ravel/system/infrastructure/apiroute/openapi/OpenApiSourceClient.java`
- Create: `ravel-system/src/main/java/com/ravel/system/infrastructure/apiroute/openapi/OpenApiRouteParser.java`
- Create: `ravel-system/src/main/java/com/ravel/system/infrastructure/apiroute/openapi/UpstreamAllowlistValidator.java`
- Create: `ravel-system/src/main/java/com/ravel/system/infrastructure/apiroute/persistence/*.java`
- Create: `ravel-system/src/main/java/com/ravel/system/adapter/web/ApiKeyController.java`
- Create: `ravel-system/src/main/java/com/ravel/system/adapter/web/ApiRouteController.java`
- Create: `ravel-system/src/test/java/com/ravel/system/infrastructure/apiroute/openapi/OpenApiRouteParserTest.java`
- Create: `ravel-system/src/test/java/com/ravel/system/adapter/web/ApiKeyControllerMockMvcTest.java`

**Interfaces:**
- `ApiRouteApplicationService.sync(SyncApiRoutesCommand): ApiRouteSyncSummaryView`
- `ApiRouteApplicationService.list(ListApiRoutesQuery): PageResult<ApiRouteView>`
- `ApiRouteApplicationService.disable(DisableApiRouteCommand): ApiRouteView`
- `OpenApiRouteParser.parse(OpenApiDocument, OpenApiSourcePolicy): List<ParsedApiRoute>`
- `UpstreamAllowlistValidator.validate(URI): ValidatedUpstream`

- [ ] **Step 1: Write failing parser and MockMvc tests**

Test stable RouteCode from `operationId` or method/path hash, path/method validation, HTTPS and allowlist enforcement, rejection of loopback/private/metadata addresses, stale operation handling and permission/tenant checks for every controller endpoint.

- [ ] **Step 2: Run tests to verify they fail**

Run `D:\apache-maven-3.9.16\bin\mvn.cmd -pl ravel-system -Dtest=OpenApiRouteParserTest,ApiKeyControllerMockMvcTest test`.
Expected result: compilation failure because route domain, parser and controllers are absent.

- [ ] **Step 3: Implement route model, source CRUD, parser and adapters**

Implement `ApiRoute` as a global aggregate with `auth_required=true` and `acl_enabled=true`. Source CRUD stores only URL metadata and Secret references. Sync accepts `sourceCode`, reads OpenAPI through the allowlist client, upserts current routes, marks missing operations `STALE`, revokes grants, deletes stale APISIX routes and emits reconciliation events. Controllers validate DTOs, map to Commands/Queries and translate domain errors without business decisions.

- [ ] **Step 4: Run tests to verify they pass**

Run the same Maven command and all API-Key application tests. Expected result: PASS, including platform administrator cross-tenant reads and denied ordinary tenant cross-tenant access.

- [ ] **Step 5: Commit**

```bash
git add ravel-system/src/main/java/com/ravel/system/domain/apiroute ravel-system/src/main/java/com/ravel/system/application/apiroute ravel-system/src/main/java/com/ravel/system/infrastructure/apiroute ravel-system/src/main/java/com/ravel/system/adapter/web/ApiKeyController.java ravel-system/src/main/java/com/ravel/system/adapter/web/ApiRouteController.java ravel-system/src/test/java/com/ravel/system/infrastructure/apiroute ravel-system/src/test/java/com/ravel/system/adapter/web
git commit -m "feat: add OpenAPI route catalog and API key endpoints"
```

### Task 7: Frontend API-Key and route authorization experience

**Files:**
- Create: `ravel-fe/src/api/apiKey.ts`
- Create: `ravel-fe/src/views/api-key/ApiKeyPage.vue`
- Create: `ravel-fe/src/views/api-key/components/ApiKeyEditorDrawer.vue`
- Create: `ravel-fe/src/views/api-key/components/ApiKeyAuthorizationDrawer.vue`
- Create: `ravel-fe/src/views/api-key/components/ApiRouteSyncPanel.vue`
- Create: `ravel-fe/src/views/api-key/components/GatewaySyncFailuresPanel.vue`
- Modify: `ravel-fe/src/router/index.ts`
- Modify: `ravel-fe/src/layouts/AppShell.vue`
- Modify: `ravel-fe/src/styles/**` only when required by the existing design system
- Test: `ravel-fe/src/views/api-key/__tests__/ApiKeyPage.spec.ts`

**Interfaces:**
- API client methods mirror the HTTP contracts in the spec and never expose secret values on list/detail requests.
- `ApiKeyPage` consumes `ApiKeyView`, `ApiKeyCreatedView`, `ApiRouteView`, `ApiRouteSyncSummaryView` and `GatewaySyncFailureView` types.

- [ ] **Step 1: Write failing component tests**

Assert list loading, empty state, create drawer validation, one-time Secret reveal with copy action, rotate confirmation, authorization replacement with quota feedback, sync progress, failed/dead target badges and route navigation. Assert the Secret is cleared when the drawer closes and not persisted in localStorage.

- [ ] **Step 2: Run tests to verify they fail**

Run `npm run test -- --run src/views/api-key/__tests__/ApiKeyPage.spec.ts` from `G:\Ravel\ravel-fe`.
Expected result: FAIL because the API client and view components are absent.

- [ ] **Step 3: Implement the page and route**

Follow the existing Ravel visual language with a dense but calm table, status chips, clear sync state, optimistic loading boundaries, keyboard-friendly drawers, and a confirmation step for destructive actions. The authorization drawer groups API routes by service and displays current, pending, failed and stale states. Keep one-time Secret display visually prominent and state that it cannot be recovered after closing.

- [ ] **Step 4: Run tests and production build**

Run `npm run test -- --run src/views/api-key/__tests__/ApiKeyPage.spec.ts` and `npm run build` from `G:\Ravel\ravel-fe`. Expected result: PASS and a successful Vite build.

- [ ] **Step 5: Commit**

```bash
git add ravel-fe/src/api/apiKey.ts ravel-fe/src/views/api-key ravel-fe/src/router/index.ts ravel-fe/src/layouts/AppShell.vue ravel-fe/src/styles ravel-fe/src/views/api-key/__tests__
git commit -m "feat: add API key authorization experience"
```

### Task 8: End-to-end verification and deployment documentation

**Files:**
- Create: `ravel-system/src/test/java/com/ravel/system/ApiKeyApisixIntegrationTest.java`
- Create: `ravel-system/src/test/resources/application-api-key-test.yml`
- Modify: `ravel-deploy/apisix-cluster/README.md`
- Create: `ravel-deploy/apisix-cluster/api-key-admin-api-smoke.ps1`
- Modify: `ravel-system/src/main/resources/application.yml`
- Create: `docs/api-key-apisix-runbook.md`

**Interfaces:**
- Test profile uses a mock APISIX Admin API and a test PostgreSQL instance, never production credentials.
- Smoke script accepts `APISIX_ADMIN_URL` and `APISIX_ADMIN_KEY` from environment and never stores them in the repository.

- [ ] **Step 1: Write the failing integration tests**

Cover create → bind → authorize → Outbox relay → mock APISIX Consumer and Route payload, unauthorized route rejection, disable/delete revocation, platform administrator cross-tenant read, tenant suspension denial, dead-letter retry and stale OpenAPI operation removal.

- [ ] **Step 2: Run tests to verify failures**

Run `D:\apache-maven-3.9.16\bin\mvn.cmd -pl ravel-system -Dtest=ApiKeyApisixIntegrationTest test`.
Expected result: any missing integration wiring or assertion is reported before final verification.

- [ ] **Step 3: Implement test profile, smoke script and runbook**

Document local port-forward to `apisix-admin:9180`, the `X-API-KEY` requirement, the expected Consumer/HMAC/ACL shape, secret injection, Outbox monitoring and dead-letter recovery. The smoke script must create a disposable route/consumer only when explicitly invoked and delete it in a finally block.

- [ ] **Step 4: Run the complete verification suite**

Run:

```powershell
D:\apache-maven-3.9.16\bin\mvn.cmd clean verify
Set-Location G:\Ravel\ravel-fe
npm run test -- --run
npm run build
```

Expected result: all Maven tests pass, frontend tests pass, Vite build passes, `git status --short` is empty, and no secret appears in tracked files or test reports.

- [ ] **Step 5: Commit**

```bash
git add ravel-system/src/test ravel-deploy/apisix-cluster/README.md ravel-deploy/apisix-cluster/api-key-admin-api-smoke.ps1 ravel-system/src/main/resources/application.yml docs/api-key-apisix-runbook.md
git commit -m "test: verify API key APISIX integration and runbook"
```

## Plan Self-Review

- Spec coverage maps to Task 1 for schema and configuration, Task 2 for domain rules and encryption, Task 3 for CQRS and quotas, Task 4 for APISIX anti-corruption, Task 5 for Outbox/retry/dead-letter and lifecycle hooks, Task 6 for OpenAPI route synchronization and HTTP contracts, Task 7 for the commercial frontend, and Task 8 for integration acceptance and deployment.
- Type consistency is anchored by `ApiKeyBinding`, `ApiKeySecretProtector`, `ApisixConsumerPort`, `ApisixRoutePort`, `ApiKeyApplicationService`, `ApiKeyAuthorizationApplicationService`, `ApiRouteApplicationService` and the Query Repository interfaces listed in each task.
- Review Focus conditions are each pinned to a test in Tasks 2, 3, 4, 5 and 6.
- No task writes product code before its failing test, and every task ends with a focused verification command and a separate commit.
- The plan leaves implementation-level choices such as WebClient bean naming and pagination utility details to the builder while fixing all decisions that affect security, persistence, event consistency and user-visible behavior.
