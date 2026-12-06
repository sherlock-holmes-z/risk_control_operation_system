# 风控运营系统

对业务请求做实时风控决策，并对命中高危的请求进行人工审核处置。系统由两个引擎组成，对外统一走网关：

- **网关**（`gateway`，端口 8080）：系统对外的唯一入口，按路径把流量转给下游。
- **决策服务**（`decision-service`，端口 8081）：高并发、低延迟的实时规则求值。
- **运营服务**（`operation-service`，端口 8082）：异步、状态机驱动的审核工单流转。

## 技术栈

| 类别 | 选型 |
| --- | --- |
| 语言 / 运行时 | Java 21 |
| 框架 | Spring Boot 4.1.x、Spring Cloud 2025.1.x |
| 服务发现 / 配置 | k8s Service + CoreDNS、ConfigMap（暂不引入 Nacos） |
| 限流熔断 | Sentinel |
| 规则引擎 | 自研轻量引擎（Aviator 表达式） |
| 名单存储 | OceanBase 分区表 + Redis + BloomFilter + ES |
| 消息 | RocketMQ（业务事件）、Kafka（决策流水） |

## 目录结构

```
.
├── pom.xml                     # 根 POM（多模块、版本统一管理）
├── gateway/                    # 网关（对外入口）
├── decision-service/           # 决策服务
├── operation-service/          # 运营服务
├── deploy/k8s/                 # Kubernetes 部署清单
├── docker-compose.yml          # 本地开发依赖（Redis/Kafka/RocketMQ）
├── docs/
│   ├── adr/                    # 架构决策记录
│   └── agents/                 # agent skills 配置
├── GLOSSARY.md                 # 领域术语表
└── .github/workflows/ci.yml    # CI
```

## 构建

```bash
# 需要 JDK 21
mvn -B verify
```

只构建某个模块：

```bash
mvn -B -pl decision-service -am verify
```

## 本地运行

```bash
mvn -B -pl decision-service spring-boot:run
mvn -B -pl operation-service spring-boot:run
# 网关默认按服务名走 k8s 发现，本机没有集群时用环境变量指到本机地址
DECISION_SERVICE_URI=http://localhost:8081 mvn -B -pl gateway spring-boot:run
```

健康检查：

```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
```

## 决策 API

```bash
curl -X POST http://localhost:8080/api/v1/decisions \
  -H 'Content-Type: application/json' \
  -d '{"scenario":"TRANSFER","features":{"accountId":"A-1001","amount":120000}}'
```

```json
{"decisionId":"9f1c...","disposition":"PASS","hits":[]}
```

处置取值见 [`GLOSSARY.md`](GLOSSARY.md)。骨架阶段固定返回 `PASS`，规则求值与名单匹配在后续 ticket 接入。

## 本地依赖

```bash
docker compose up -d redis kafka rocketmq-namesrv rocketmq-broker
```

OceanBase 本地实例默认在 `docker-compose.yml` 中注释掉（镜像大、需初始化租户），可按需启用或使用团队共享实例。

## 镜像

推到 `main` 后 CI 会构建并推送三个镜像到 GHCR，tag 为 commit SHA 与 `latest`：

```
ghcr.io/sherlock-holmes-z/risk_control_operation_system/gateway:<sha>|latest
ghcr.io/sherlock-holmes-z/risk_control_operation_system/decision-service:<sha>|latest
ghcr.io/sherlock-holmes-z/risk_control_operation_system/operation-service:<sha>|latest
```

镜像里装的是 `build` 作业测过的那份 jar（走 artifact 传递，不重新编译）。本地没有 Docker 时，这是产出镜像的唯一途径。

仓库是公开的，用 `GITHUB_TOKEN` 推送的包跟随仓库可见性，因此集群可以直接匿名拉取，清单里不需要 `imagePullSecrets`。

如果某个包在创建时仓库还是私有的，它会是私有包，需要手动改一次可见性（包页面 → Package settings → Change visibility → Public）。确实要用私有包时，才需要给命名区建凭据并在 Deployment 上加回 `imagePullSecrets`：

```bash
kubectl create secret docker-registry ghcr-pull \
  --namespace risk-control \
  --docker-server=ghcr.io \
  --docker-username=<你的 GitHub 用户名> \
  --docker-password=<带 read:packages 的 PAT>
```

## 部署到 Kubernetes

```bash
# 1. 构建镜像（CI 已推时跳过；本地验证用 local tag）
mvn -B package
docker build -f gateway/Dockerfile           -t risk-control/gateway:local           gateway
docker build -f decision-service/Dockerfile  -t risk-control/decision-service:local  decision-service
docker build -f operation-service/Dockerfile -t risk-control/operation-service:local operation-service

# 2. 部署
kubectl apply -f deploy/k8s/
```

清单包含 Namespace、ServiceAccount 与发现所需的 RBAC、ConfigMap、三个服务的 Deployment 与 Service（ClusterIP），以及启动/就绪/存活探针与资源配额。应用配置通过 ConfigMap 挂载到容器 `/config`，由 `SPRING_CONFIG_ADDITIONAL_LOCATION` 生效；ConfigMap 内容是各模块 `application.yml` 的副本，两者的一致性由 `gateway` 模块的 `DeployConfigConsistencyTest` 守住。服务发现用 k8s Service + Spring Cloud Kubernetes，网关按 `lb://decision-service` 路由。

## 文档

- [`GLOSSARY.md`](GLOSSARY.md)：领域术语，写代码与 issue 时统一用词。
- [`docs/adr/`](docs/adr/)：架构决策记录（双引擎拆分、自研规则引擎、名单存储、服务治理）。
- [`docs/agents/`](docs/agents/)：agent skills 的运行配置（issue tracker、triage 标签、领域文档）。

## 进度

需求与任务拆解全部记录在 GitHub Issues：

- [#1 风控运营系统：决策引擎 + 运营工单（双引擎 MVP）](https://github.com/sherlock-holmes-z/risk_control_operation_system/issues/1)——spec
- #2–#9：tracer-bullet 实施票，按 blocking 依赖逐个推进

当前仓库已完成**基础设施**与 **#2 双服务骨架 + 最小决策链路**：三个模块可构建，决策 API 与网关转发各有 HTTP 契约测试，k8s 清单含 RBAC 与 ConfigMap。

尚未验证的部分：k8s Service 解析与集群内注册发现没有在真实集群跑过（开发机没有 docker/kubectl），清单只做了静态核对。业务代码从 #3 开始。
