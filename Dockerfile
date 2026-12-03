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
# Alpine 版にする（Ubuntu 版は perl など使わない OS パッケージが多く、修正版の出ていない脆弱性が残るため）
FROM eclipse-temurin:21-jre-alpine AS production
# ベースイメージが作られたあとに出た OS パッケージの修正を取り込む
RUN apk upgrade --no-cache
# root 以外のユーザーで動かす
RUN addgroup -S -g 1001 app && adduser -S -u 1001 -G app app
WORKDIR /app
COPY --from=build --chown=app:app /app/build/libs/*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
