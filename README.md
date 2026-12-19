# Ravel

Ravel 是一套面向企业级 SaaS 的多租户微服务开发平台基线，采用 JDK 21、Spring Boot 4.1.4 GA、Spring Cloud、Spring Cloud
Alibaba、Nacos、Spring Security、MyBatis-Plus、动态数据源、PostgreSQL、Redis Cluster 和 Flyway。

当前仓库重点提供可以直接扩展的微服务骨架、DDD-COLA 分层、CQRS 命令查询分离、充血领域模型、JWT 多租户上下文、持久化 IAM
和可运行的管理控制台。仓库不提供单体启动器，Gateway、Auth 和 System 都是独立可部署服务。

## 模块

| 模块                                      | 作用                                          |
|-----------------------------------------|---------------------------------------------|
| `ravel-dependencies`                    | 统一依赖版本入口                                    |
| `ravel-common`                          | 统一响应、异常处理、Trace ID                          |
| `ravel-api`                             | 跨服务 DTO 与声明                                 |
| `ravel-starters/ravel-security-starter` | JWT Resource Server、租户上下文、租户请求过滤器           |
| `ravel-starters/ravel-storage-starter` | 文件元数据、MinIO、病毒扫描、预签名下载、异步删除和死信重试 |
| `ravel-gateway`                         | Gateway WebFlux、边缘 JWT 校验、CORS、Nacos 路由     |
| `ravel-auth`                            | 基于 MyBatis-Plus 的持久化用户登录、角色权限加载和 JWT 签发     |
| `ravel-system`                          | 租户与 IAM 微服务，包含组织、用户、角色、菜单、产品包、CQRS 和 RBAC   |
| `ravel-deploy`                          | Docker Compose、服务镜像构建和 Kubernetes 基础清单      |
| `ravel-fe`                              | Vue 3 + TypeScript SaaS 管理控制台，包含登录、工作台、治理中心和运营工具 |

架构约束和演进路线见 [ARCHITECTURE.md](ARCHITECTURE.md)。

## 版本基线

- JDK `21`
- Spring Boot `4.1.4`
- Spring Cloud `2025.1.0`
- Spring Cloud Alibaba `2025.1.0.0`
- Nacos Java Client `3.2.4`
- MyBatis-Plus `3.5.17`
- dynamic-datasource-spring-boot4-starter `4.6.0`
- Maven `3.9.16`

Spring Cloud 2025.1 的官方版本校验目前只接受 Spring Boot 4.0 系列。你明确要求使用 Boot
4.1.4，因此服务配置中关闭了 `spring.cloud.compatibility-verifier`，并通过 Maven 全量构建和 Gateway 运行验证确认当前组合可用。升级
Spring Cloud 时应重新启用校验并按官方兼容矩阵选择版本。

## DDD-COLA 与 CQRS 示例

`ravel-system` 作为一个独立微服务，内部保留租户、订阅和 IAM 边界上下文。租户域和 RBAC 用例采用以下分层。

```text
com.ravel.system
├── adapter.web
│   └── TenantController                 # 入站适配器，只负责协议转换
├── application.tenant
│   ├── TenantView                       # 应用层读模型
│   ├── command
│   │   ├── CreateTenantCommand
│   │   └── CreateTenantCommandHandler   # 写模型命令处理器
│   └── query
│       ├── GetCurrentTenantQuery
│       └── GetCurrentTenantQueryHandler # 读模型查询处理器
├── domain.tenant
│   ├── Tenant                           # 充血聚合根和状态行为
│   ├── TenantId                         # 租户标识值对象
│   ├── TenantStatus
│   └── TenantRepository                 # 领域仓储端口
└── infrastructure.persistence
    ├── TenantPO                         # MyBatis-Plus 持久化对象
    ├── mapper.TenantMapper              # BaseMapper
    └── MybatisPlusTenantRepository      # 仓储适配器，绑定 master 数据源
```

领域对象负责名称校验、租户状态转换和生命周期规则。Controller 不直接访问 Mapper，应用层通过命令处理器和应用服务编排用例，基础设施层实现领域仓储端口和
MyBatis-Plus 持久化适配器。

## 持久化认证和完整 RBAC

认证服务已经从内存用户切换到 `ravel_user`、`ravel_role`、`ravel_menu` 和关系表。登录时使用 `tenantId + username` 查询用户，密码使用
Spring Security DelegatingPasswordEncoder 校验，JWT 中携带租户、角色和权限声明。

系统服务提供以下管理接口。

- `/api/system/tenants` 企业空间创建、查询和重命名
- `/api/system/users` 用户创建、编辑、删除和角色关系管理
- `/api/system/organizations` 组织单元管理
- `/api/system/roles` 角色管理和角色菜单关系管理
- `/api/system/menus` 菜单和操作权限管理
- `/api/system/packages` 产品包目录管理
- `/api/system/tenant/package` 企业产品包分配和查询

所有业务查询都通过当前 JWT 租户上下文增加 `tenant_id` 条件。关系表同时保存 `tenant_id`，避免仅依赖 ID
关联产生越租户访问。平台管理员令牌只能从 `platform` 租户发起跨租户读取，并且必须显式提交目标租户。企业管理员只能访问自己的租户。

## 已确认的 SaaS 业务规则

- 用户名只在租户内唯一。平台管理员账号属于 `platform` 租户，因此平台管理员之间也不允许重名。
- 租户删除是永久软删除。删除记录保留 30 天，配置项为 `RAVEL_TENANT_RETENTION_DAYS`，到期后由独立清理任务执行物理清理。
- 租户暂停后拒绝登录、读取和业务写入。平台管理员也不能绕过暂停状态读取该租户。
- 套餐过期后提供 7 天宽限期。宽限期只允许账单查看、数据导出和客服支持读取，登录、租户管理和新业务写入均拒绝。
- 套餐降级超出配额时保留已有数据，进入 30 天 `DOWNGRADE_REMEDIATION` 状态，禁止新增超额资源。补齐套餐或清理数据后恢复正常。
- 共享库、独立库和混合隔离模式在租户创建后不可在线切换。
- 行权限支持固定 DSL 和受限只读 SQL 谓词。SQL 只允许表达式，不允许注释、分号和 DDL/DML 关键字。
- 字段脱敏支持掩码、哈希、部分显示和完全隐藏。
- 租户、用户、组织、角色和菜单都使用软删除字段。

默认迁移会创建 `demo` 企业、`platform` 平台空间、演示管理员和 Starter、Growth
产品包。开发登录信息是 `demo / admin / change-me-now`，平台管理员也可以使用 `platform / admin / change-me-now`
登录。生产环境必须替换密码和初始化策略。

## ORM 和动态数据源

业务服务已经移除 Spring Data JPA，使用 MyBatis-Plus 3.5.17。认证服务和系统服务共享 PostgreSQL IAM 表模型。

`ravel-system` 使用 `dynamic-datasource-spring-boot4-starter` 4.6.0，默认数据源名称为 `master`
，仓储适配器使用 `@DS("master")`。后续可以在配置中心增加 `read`、`archive` 或按租户路由的数据源，不需要改动领域层和应用层。

配置样例位于 `ravel-system/src/main/resources/application.yml`。

```yaml
spring:
  datasource:
    dynamic:
      primary: master
      strict: true
      datasource:
        master:
          url: jdbc:postgresql://${DB_HOST}:${DB_PORT}/${DB_NAME}
          username: ${DB_USERNAME}
          password: ${DB_PASSWORD}

mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true
```

Flyway 迁移位于两个服务的 `db/migration` 目录。认证服务使用 `ravel_auth_flyway_history`
，系统服务使用 `ravel_system_flyway_history`，这样两个服务可以共享业务表而不会互相覆盖 Flyway 记录。

核心 IAM 迁移包含全局租户、组织、用户、角色、菜单、用户角色、角色菜单、产品包和企业产品包关系。System 当前迁移版本为 V13，包含文件元数据和 MinIO 删除任务死信表。Auth 当前迁移版本为 V5。已发布迁移保持不可变，后续结构变更使用新版本脚本。

## 环境配置

复制 `.env.example` 到本机的 `.env`，填写密码和 JWT 密钥。不要将 `.env` 提交到版本库。源码中没有你提供的真实密码。

模板中已保留你的中间件地址和 Nacos namespace 占位。

```dotenv
NACOS_SERVER_ADDR=106.75.31.183:8848
NACOS_USERNAME=nacos
NACOS_PASSWORD=CHANGE_ME
NACOS_CONFIG_NAMESPACE=792a0bd7-c1c8-4bc5-89d3-b877a34ec24a
NACOS_DISCOVERY_NAMESPACE=792a0bd7-c1c8-4bc5-89d3-b877a34ec24a
NACOS_GROUP=RAVEL
DB_HOST=106.75.31.183
DB_PORT=5432
DB_NAME=ravel
DB_USERNAME=postgres
DB_PASSWORD=CHANGE_ME
REDIS_NODES=106.75.31.183:6371,106.75.31.183:6372,106.75.31.183:6373,106.75.31.183:6374,106.75.31.183:6375,106.75.31.183:6376
REDIS_USERNAME=admin
REDIS_PASSWORD=CHANGE_ME
RAVEL_JWT_SECRET=CHANGE_ME_WITH_AT_LEAST_32_RANDOM_BYTES
MINIO_ENDPOINT=http://127.0.0.1:9000
MINIO_ACCESS_KEY=CHANGE_ME
MINIO_SECRET_KEY=CHANGE_ME
MINIO_REGION=cn-dev-1
MINIO_BUCKET=ravel-platform
RAVEL_STORAGE_MAX_FILE_SIZE_BYTES=52428800
RAVEL_STORAGE_ALLOWED_EXTENSIONS=pdf,png,jpg,jpeg,gif,webp,txt,csv,xlsx,docx,zip
RAVEL_STORAGE_ALLOWED_CONTENT_TYPES=application/pdf,image/png,image/jpeg,image/gif,image/webp,text/plain,text/csv,application/zip,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,application/vnd.openxmlformats-officedocument.wordprocessingml.document
RAVEL_STORAGE_VIRUS_SCAN_ENABLED=false
RAVEL_STORAGE_VIRUS_SCANNER_HOST=127.0.0.1
RAVEL_STORAGE_VIRUS_SCANNER_PORT=3310
RAVEL_STORAGE_DOWNLOAD_URL_TTL=5m
RAVEL_STORAGE_DELETION_MAX_ATTEMPTS=8
```

## 构建

Windows PowerShell：

```powershell
& 'D:\apache-maven-3.9.16\bin\mvn.cmd' clean verify
```

构建会生成三个可执行 Spring Boot 包。

```text
ravel-gateway/target/ravel-gateway-0.1.0-SNAPSHOT.jar
ravel-auth/target/ravel-auth-0.1.0-SNAPSHOT.jar
ravel-system/target/ravel-system-0.1.0-SNAPSHOT.jar
```

## 启动

1. 确认 Nacos、PostgreSQL 和 Redis Cluster 可访问。
2. 为每个服务设置环境变量，或在启动终端加载本地 `.env`。
3. 启动 `ravel-auth` 和 `ravel-system`，让它们注册到 Nacos。
4. 启动 `ravel-gateway`，通过 `8080` 访问统一入口。

示例命令如下。

```powershell
$env:RAVEL_JWT_SECRET = '在本机设置一个至少 32 字节的随机值'
& java -jar .\ravel-auth\target\ravel-auth-0.1.0-SNAPSHOT.jar
& java -jar .\ravel-system\target\ravel-system-0.1.0-SNAPSHOT.jar
& java -jar .\ravel-gateway\target\ravel-gateway-0.1.0-SNAPSHOT.jar
```

## API

认证服务从 PostgreSQL 读取用户、角色和菜单权限。生产环境可以继续接入 OIDC、企业微信或钉钉身份源，并保留本地管理员作为应急入口。

```http
POST /api/auth/login
Content-Type: application/json
X-Tenant-Id: demo

{"username":"admin","password":"change-me-now","tenantId":"demo"}
```

创建租户是 CQRS 命令接口，需要 `PLATFORM_ADMIN` 角色。

```http
POST /api/system/tenants
Authorization: Bearer <accessToken>
Content-Type: application/json

{"tenantId":"acme","name":"Acme"}
```

查询当前租户是 CQRS 查询接口。

```http
GET /api/system/tenant/me
Authorization: Bearer <accessToken>
```

系统服务从 JWT 的 `tenant_id` 声明建立 `TenantContext`。如果同时提交 `X-Tenant-Id`
，它必须和令牌中的租户一致，否则返回 `403`。每个请求结束时上下文都会清理，异步任务需要显式使用 `TenantContext.wrap`
或 `TenantContext.withTenant` 传递租户。

## 前端控制台

`ravel-fe` 使用 Vue 3、TypeScript、Vite、Pinia、Vue Router、Lucide 图标和 Naive UI。UI
采用深色治理侧栏、浅色内容画布、渐变品牌视觉和卡片式数据层级，包含登录页、工作台、企业管理、用户管理、组织架构、角色管理、菜单管理、授权中心、产品包、文件管理、代码生成、调度任务和 API 调用量页面。

运营工具的领域边界和接口契约见 [docs/frontend-operations-domain-contract.md](docs/frontend-operations-domain-contract.md)。文件管理通过 `ravel-storage-starter` 提供的应用服务访问 MinIO，`ravel-system` 只实现 starter 的仓储和 Outbox 端口。文件二进制不进入数据库，文件元数据和租户归属写入 `ravel_file_asset`。元数据事务同时写入 `ravel_storage_deletion_task` 或 `ravel_outbox_event`，提交后由 Outbox Relay 和删除 Worker 异步处理。删除达到最大重试次数后会写入 `ravel_storage_deletion_dead_letter`。

前端开发命令如下。

```powershell
cd .\ravel-fe
npm install
npm run dev
npm run build
```

默认 API 前缀是 `/api`。开发服务器会把 `/api` 代理到 `http://127.0.0.1:8080`，因此在 `5173` 打开的页面也会经过 Gateway 登录。通过 `VITE_API_BASE_URL` 可以切换到其他 Gateway 地址。修改 `ravel-fe/vite.config.ts` 后需要重启 `npm run dev`。

Gateway 基于 Spring Cloud Gateway 5，路由配置位于 `spring.cloud.gateway.server.webflux.routes`。如果 Gateway 能访问健康检查但 `/api/auth/login` 返回 `404`，请确认使用了最新的 `ravel-gateway/src/main/resources/application.yml` 并重启 Gateway。

## 集成测试

系统模块包含 Testcontainers PostgreSQL 集成测试。默认 Maven 测试不启动 Docker 容器，避免本地开发被 Docker 环境阻断。启用真实
PostgreSQL 集成测试时执行：

```powershell
$env:RAVEL_RUN_INTEGRATION = 'true'
& 'D:\apache-maven-3.9.16\bin\mvn.cmd' -pl ravel-system -am test
```

认证服务也有独立的 PostgreSQL 集成测试。

```powershell
$env:RAVEL_RUN_INTEGRATION = 'true'
& 'D:\apache-maven-3.9.16\bin\mvn.cmd' -pl ravel-auth -am -Dtest=AuthPostgresIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test
```

系统服务的 MockMvc 集成测试会验证平台管理员跨租户读取，以及租户暂停后登录外的读写访问均被拒绝。

```powershell
$env:RAVEL_RUN_INTEGRATION = 'true'
& 'D:\apache-maven-3.9.16\bin\mvn.cmd' -pl ravel-system -am `
  -Dtest=SystemMockMvcSecurityIntegrationTest,SystemPostgresIntegrationTest `
  -Dsurefire.failIfNoSpecifiedTests=false test
```

本阶段还增加了独立的 Query View、行权限 DSL 编译器、SQL 白名单谓词构造器、字段脱敏 Advice、Outbox Relay、死信重试、租户清理
Worker 和配额消费服务。

## 容器部署

本地微服务部署基线位于 `ravel-deploy`。

```powershell
docker compose -f .\ravel-deploy\docker-compose.yml up --build
```

Sentinel、Seata、SkyWalking 和 ELK 组件位于可选观测性编排文件，避免开发环境默认拉取大镜像。

```powershell
docker compose -f .\ravel-deploy\docker-compose.yml `
  -f .\ravel-deploy\docker-compose.observability.yml `
  --profile observability up --build
```

服务配置通过 `RAVEL_SENTINEL_ENABLED`、`RAVEL_SEATA_ENABLED`、`SENTINEL_DASHBOARD`、
`SEATA_GROUP`、`SW_AGENT_NAME` 和 `SW_AGENT_COLLECTOR_BACKEND_SERVICES` 注入。SkyWalking Java Agent
需要在镜像中挂载企业批准的 agent 目录后，通过 `JAVA_TOOL_OPTIONS=-javaagent:/opt/skywalking/agent/skywalking-agent.jar`
启用。控制台日志默认使用 ECS 结构化格式，Logstash 或 Elastic Agent 可以直接采集。

Kubernetes 应用清单位于 `ravel-deploy/k8s/ravel-services.yaml`。其中镜像地址和 Secret 都是占位值，生产环境需要接入企业镜像仓库和
Secret 管理系统。

## 生产化前必须完成的事项

- 为所有租户业务表增加 `tenant_id`、联合索引和数据访问层强制过滤
- 使用 OIDC 或密钥管理系统提供 JWT 签名与轮换
- 配置服务间身份、mTLS、限流、熔断和审计日志
- 将 Flyway 迁移交给独立发布步骤，生产应用关闭自动迁移
- 增加 Testcontainers 集成测试、OpenTelemetry 和 Prometheus/Grafana 观测
- 重新评估 Spring Cloud 与 Spring Boot 4.1.4 的官方兼容矩阵，升级后恢复兼容性校验
