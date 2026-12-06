# syntax=docker/dockerfile:1

# 构建前置：在仓库根目录执行 mvn -B package 生成 target/*.jar
# 构建：docker build -f operation-service/Dockerfile -t risk-control/operation-service:local operation-service
FROM eclipse-temurin:21-jre

WORKDIR /app

# 基础镜像（Ubuntu 系）已经占了 uid/gid 1000，直接按数字复用，不再新建用户；
# 与 deploy/k8s 里的 runAsUser: 1000 对齐。
COPY --chown=1000:1000 target/*.jar app.jar

USER 1000

EXPOSE 8082

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-XX:+UseG1GC", "-jar", "/app/app.jar"]
