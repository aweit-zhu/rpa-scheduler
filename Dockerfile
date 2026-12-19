# ---- 1. 前端：打包 Vue 畫面 ----
FROM node:20-alpine AS frontend
WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
# 輸出到 /app/backend/src/main/resources/static
RUN npm run build

# ---- 2. 後端：打包 Spring Boot（含前端畫面）----
FROM maven:3.9-eclipse-temurin-17 AS backend
WORKDIR /app/backend
COPY backend/pom.xml ./
RUN mvn -q -B dependency:go-offline
COPY backend/src ./src
COPY --from=frontend /app/backend/src/main/resources/static ./src/main/resources/static
RUN mvn -q -B package -DskipTests

# ---- 3. 執行：Playwright 官方映像檔，已內建瀏覽器與所需的系統套件 ----
FROM mcr.microsoft.com/playwright/java:v1.49.0-noble
WORKDIR /app
COPY --from=backend /app/backend/target/rpa-scheduler-1.0.0.jar app.jar
ENV SPRING_PROFILES_ACTIVE=docker \
    PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=1 \
    TZ=Asia/Taipei
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
