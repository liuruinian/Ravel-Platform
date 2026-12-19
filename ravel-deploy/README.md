# Ravel 部署基线

## Docker Compose

`docker-compose.yml` 提供本地微服务形态的 PostgreSQL、Redis、Nacos、认证服务、系统服务和 Gateway。所有密码都是本地占位值，部署前必须通过环境变量或
Secret 替换。

```powershell
docker compose -f .\ravel-deploy\docker-compose.yml up --build
```

Gateway 会在 `http://localhost:8080` 提供统一入口。认证服务监听 `8081`，系统服务监听 `8082`。

## Kubernetes

`k8s/ravel-services.yaml` 只提供 Ravel 应用层的基础 Deployment 和 Service。PostgreSQL、Redis、Nacos 建议由平台团队使用托管服务或独立
Operator 部署。请先修改镜像仓库、运行时 ConfigMap 和 Secret，再执行：

```powershell
kubectl apply -f .\ravel-deploy\k8s\ravel-services.yaml
```

生产环境需要补充 NetworkPolicy、PodDisruptionBudget、HPA、Ingress、镜像签名和 Secret 管理方案。
