# syntax=docker/dockerfile:1

# 构建前置：在仓库根目录执行 mvn -B package 生成 target/*.jar
# 构建：docker build -f operation-service/Dockerfile -t risk-control/operation-service:local operation-service
FROM eclipse-temurin:21-jre

WORKDIR /app

RUN groupadd --system --gid 1000 app \
    && useradd --system --uid 1000 --gid 1000 --create-home app

COPY --chown=app:app target/*.jar app.jar

USER 1000

EXPOSE 8082

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-XX:+UseG1GC", "-jar", "/app/app.jar"]
