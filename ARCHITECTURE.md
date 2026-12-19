# Ravel 企业级 SaaS 微服务平台

Ravel 采用 Maven 多模块、DDD-COLA 分层、CQRS 命令查询分离和配置外置的方式构建企业级 SaaS
平台。每个可部署服务保持适配器、应用、领域和基础设施边界，避免控制器直接依赖持久化实现。

## 当前模块

```text
ravel
├── ravel-dependencies                 # 统一依赖版本和插件管理
├── ravel-common                       # 响应模型、错误码、TraceId、Web 异常处理
├── ravel-api                          # 跨服务 DTO 和声明
├── ravel-starters
│   └── ravel-security-starter         # JWT、租户上下文、方法鉴权约定
├── ravel-gateway                      # Gateway WebFlux、边缘鉴权和路由
├── ravel-auth                         # 登录和令牌服务
├── ravel-system                       # DDD-COLA/CQRS 租户和 RBAC 系统服务
└── ravel-fe                           # Vue 3 管理控制台
```

当前交付只采用微服务形态。`ravel-system` 是可独立部署的租户与 IAM 微服务，内部以租户、订阅和 IAM
作为边界上下文。后续如果团队规模和发布节奏需要，可以把这些边界上下文拆成 `ravel-tenant`、`ravel-iam`
和 `ravel-subscription`，业务模型和 DAO 仍然不能跨服务共享。

## 技术基线

| 领域                   | 版本或约束                                         |
|----------------------|-----------------------------------------------|
| Java                 | JDK 21，启用 `-parameters`、UTF-8                 |
| Spring Boot          | 4.1.4 GA                                      |
| Spring Cloud         | 2025.1.0                                      |
| Spring Cloud Alibaba | 2025.1.0.0                                    |
| Nacos                | Server 3.2.4，Java Client 3.2.4                |
| ORM                  | MyBatis-Plus 3.5.17                           |
| 动态数据源                | dynamic-datasource-spring-boot4-starter 4.6.0 |
| Security             | Spring Security 7 API，资源服务验证 JWT              |
| 数据库                  | PostgreSQL，Flyway 迁移                          |
| 缓存                   | Redis Cluster，Spring Data Redis/Lettuce       |
| 构建                   | Maven 3.9.16                                  |

Spring Cloud 2025.1 的内置兼容校验只接受 Boot 4.0 系列。由于本项目明确要求 Boot
4.1.4，服务配置关闭了 `spring.cloud.compatibility-verifier`，并通过全量构建和 Gateway 运行验证当前组合。后续 Spring Cloud
出现 4.1.x 官方兼容 train 后，应移除该关闭项并恢复校验。

## DDD-COLA 分层

以 `ravel-system` 的租户聚合为例。

- `adapter.web` 负责 HTTP 协议转换、校验和响应封装
- `application.tenant.command` 负责写用例和命令处理器
- `application.tenant.query` 负责读用例和查询处理器
- `domain.tenant` 只包含聚合根、值对象、状态行为和仓储端口
- `infrastructure.persistence` 包含 MyBatis-Plus PO、Mapper 和仓储适配器

`Tenant` 是充血聚合根，负责租户名称校验以及 `activate`、`suspend` 等状态变更。`TenantId` 是不可变值对象。领域层不依赖
Spring、MyBatis-Plus 或数据库实现。

## CQRS 约束

- Command 使用不可变记录表达意图，由 CommandHandler 编排聚合和事务
- Query 使用不可变记录表达读取条件，由 QueryHandler 返回应用层读模型
- Controller 不直接调用 Mapper
- MyBatis-Plus Mapper 只存在于 infrastructure
- 读模型可以按查询性能独立演进，不能把持久化对象直接作为 API 响应
- 写模型通过领域行为修改状态，避免在 Service 中堆积贫血字段赋值

## ORM 和动态数据源

MyBatis-Plus 3.5.17 是统一 ORM。`TenantMapper` 继承 `BaseMapper<TenantPO>`，`MybatisPlusTenantRepository`
实现领域仓储端口。持久化对象 `TenantPO` 不进入 domain 包。

dynamic-datasource-spring-boot4-starter 4.6.0 负责数据源路由。当前默认数据源是 `master`，仓储适配器通过 `@DS("master")`
绑定。后续可以增加 `read`、`archive` 或按租户路由的数据源，领域和应用层不需要改变。

租户数据表必须带 `tenant_id` 并建立联合索引。平台租户表属于全局表，业务表不能照搬全局表规则。高隔离租户可以将路由策略扩展到独立
schema 或独立数据库。

## 持久化 IAM 和 RBAC

认证和系统服务共享以下 PostgreSQL 表模型。

- `ravel_user` 保存租户用户、密码摘要、组织归属和状态
- `ravel_org` 保存租户组织树
- `ravel_role` 保存租户角色
- `ravel_menu` 保存菜单、按钮和权限标识
- `ravel_user_role` 保存用户角色关系
- `ravel_role_menu` 保存角色菜单关系
- `ravel_product_package` 保存平台产品包
- `ravel_tenant_package` 保存企业产品包分配

认证服务的 `DatabaseUserDetailsService` 通过 MyBatis-Plus Mapper
读取租户用户，并加载角色编码和菜单权限。`AuthTokenService` 将 `tenant_id`、`roles` 和 `permissions` 写入 JWT。安全 starter 的
JWT Converter 统一把角色转换为 `ROLE_*`，把权限转换为 `PERM_*`，系统服务使用 `@PreAuthorize` 执行 RBAC。

## 多租户模型

- 登录令牌携带 `tenant_id`、`subject`、`roles` 和 `scopes`
- Gateway 从签名令牌执行边缘校验，服务再次作为 OAuth2 Resource Server 校验 JWT
- `TenantFilter` 解析 JWT 租户声明，并校验 `X-Tenant-Id` 是否冲突
- `TenantContext` 使用可清理的 ThreadLocal 保存当前租户
- 请求完成必须清理上下文，异步任务使用 `TenantContext.wrap` 或 `TenantContext.withTenant`
- 跨租户管理操作使用 `PLATFORM_ADMIN`，并写入审计日志
- 数据访问层缺失租户上下文时默认拒绝业务访问
- 用户、组织、角色、菜单和关系查询都显式带有当前 `tenant_id`
- 平台级产品包目录独立于企业租户，企业分配记录使用租户主键隔离

租户生命周期规则由领域聚合负责。暂停和软删除状态会阻断读取与登录，隔离模式在聚合创建后不可变。平台管理员跨租户读取必须同时满足平台租户令牌、`ROLE_PLATFORM_ADMIN`
和目标租户状态可用三个条件。

套餐过期后的宽限期只开放账单读取、数据导出和支持读取。套餐降级超额数据不自动删除，租户进入 `DOWNGRADE_REMEDIATION`，在 30
天内禁止新增超额资源，避免不可逆的数据破坏。

`TenantContext` 不参与登录凭据查询。登录请求先确定企业标识，再由 `TenantLoginContext` 绑定当前认证线程，避免用户表查询使用未验证的全局上下文。

## Nacos 配置约定

```properties
NACOS_SERVER_ADDR=106.75.31.183:8848
NACOS_USERNAME=nacos
NACOS_PASSWORD=change-me
NACOS_CONFIG_NAMESPACE=792a0bd7-c1c8-4bc5-89d3-b877a34ec24a
NACOS_DISCOVERY_NAMESPACE=792a0bd7-c1c8-4bc5-89d3-b877a34ec24a
NACOS_GROUP=RAVEL
```

服务通过 `spring.config.import` 导入 `optional:nacos:` 配置。生产环境应通过
Secret、容器环境变量或外部密钥服务提供密码。不要把密码写入 `application.yml`、示例脚本或提交历史。

推荐 Data ID：

```text
ravel-gateway-${spring.profiles.active}.yaml
ravel-auth-${spring.profiles.active}.yaml
ravel-system-${spring.profiles.active}.yaml
```

配置变更需要审计、灰度和回滚策略。

## 安全边界

1. Gateway 负责边缘认证、路由和基础限流，内部服务必须再次校验 JWT。
2. 内部服务间调用使用服务身份令牌或 mTLS，禁止以客户端单独提交的 `X-Tenant-Id` 作为授权依据。
3. 默认拒绝所有接口，使用 `@PreAuthorize` 或集中式权限映射显式放行。
4. 密码使用 Argon2id 或 BCrypt，禁止可逆加密。
5. 统一返回 `traceId`，异常响应不泄露 SQL、令牌或内部堆栈。
6. 关键操作写入不可篡改审计日志。

## 本地开发

1. 使用 PostgreSQL、Redis Cluster 和 Nacos 3.2.4 的开发实例，或在本机启动替代品。
2. 复制 `.env.example`，只在本机填入凭据。
3. 执行 `D:\apache-maven-3.9.16\bin\mvn.cmd clean verify`。
4. 启动 Gateway、Auth 和 System。
5. 生产环境使用独立 Flyway 迁移任务，应用关闭自动迁移。

## 当前实现边界和下一步演进

- OIDC、企业微信和钉钉身份源
- Refresh Token 轮换和撤销
- Outbox 已完成同事务落库、Relay 发布、指数退避重试和 DEAD 状态，跨服务 Kafka/RocketMQ 适配仍可替换 `OutboxEventTransport`
- Sentinel 和 Seata 已接入依赖与配置，Seata 默认关闭，需要部署 Seata Server 后开启
- SkyWalking Agent 参数和 ECS 结构化日志已接入，Java Agent 文件与企业日志采集策略由部署环境提供
- Testcontainers 集成测试已经覆盖租户迁移、租户命令、认证登录、平台管理员跨租户读取和暂停租户访问
- 用户、存储、项目和 API 调用量配额已经提供乐观锁消费接口，账单计费与用量计量仍需接入实际资源域
- 行权限 DSL、SQL Predicate Builder 和字段脱敏响应拦截器已提供，查询执行器需要在业务服务中传入资源列白名单
- 查询 View 和独立 Query Repository 已用于 RBAC 读路径，系统服务内部仍是多个领域的组合部署，后续可拆成独立租户服务和 IAM
  服务
