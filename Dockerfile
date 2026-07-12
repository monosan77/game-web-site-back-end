# --- Base: 開発・ビルド共通のGradle+JDK21環境 ---
FROM eclipse-temurin:21-jdk AS base
WORKDIR /app
COPY gradlew ./
COPY gradle ./gradle
COPY build.gradle settings.gradle ./
RUN chmod +x gradlew
# 依存関係を先にキャッシュさせる
RUN ./gradlew --version

# --- Development: ソースをマウントして実行 (docker-compose.ymlから利用) ---
FROM base AS development
COPY . .
EXPOSE 8080
CMD ["sh", "./gradlew", "bootRun", "--no-daemon"]

# --- Build: 本番用jarをビルド ---
FROM base AS build
COPY . .
RUN sh ./gradlew bootJar --no-daemon

# --- Production: 実行専用の軽量イメージ ---
FROM eclipse-temurin:21-jre AS production
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
