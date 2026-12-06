# 风控运营系统

对业务请求做实时风控决策，并对命中高危的请求进行人工审核处置。系统由两个引擎组成：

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
```

健康检查：

```bash
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
```

## 本地依赖

```bash
docker compose up -d redis kafka rocketmq-namesrv rocketmq-broker
```

OceanBase 本地实例默认在 `docker-compose.yml` 中注释掉（镜像大、需初始化租户），可按需启用或使用团队共享实例。

## 部署到 Kubernetes

```bash
# 1. 构建镜像
mvn -B package
docker build -f decision-service/Dockerfile  -t risk-control/decision-service:local  decision-service
docker build -f operation-service/Dockerfile -t risk-control/operation-service:local operation-service

# 2. 部署
kubectl apply -f deploy/k8s/
```

清单包含 Namespace、ConfigMap、两个服务的 Deployment 与 Service（ClusterIP），以及启动/就绪/存活探针与资源配额。应用配置通过 ConfigMap 挂载到容器 `/config`。

## 文档

- [`GLOSSARY.md`](GLOSSARY.md)：领域术语，写代码与 issue 时统一用词。
- [`docs/adr/`](docs/adr/)：架构决策记录（双引擎拆分、自研规则引擎、名单存储、服务治理）。
- [`docs/agents/`](docs/agents/)：agent skills 的运行配置（issue tracker、triage 标签、领域文档）。

## 进度

需求与任务拆解全部记录在 GitHub Issues：

- [#1 风控运营系统：决策引擎 + 运营工单（双引擎 MVP）](https://github.com/sherlock-holmes-z/risk_control_operation_system/issues/1)——spec
- #2–#9：tracer-bullet 实施票，按 blocking 依赖逐个推进

当前仓库已完成**基础设施**：多模块构建、CI、本地依赖编排、k8s 部署清单。业务代码从 #2 开始。
