.PHONY: help up down restart build logs ps db-up db-shell db-reset gradle-build test test-host up-host clean

help:
	@echo "make up           - Start app + db"
	@echo "make down         - Stop and remove containers (data kept)"
	@echo "make restart      - Restart the app container"
	@echo "make build        - Rebuild image and start"
	@echo "make logs         - Tail app logs"
	@echo "make ps           - Show container status"
	@echo "make db-up        - Start db only"
	@echo "make db-shell     - Open psql shell"
	@echo "make db-reset     - Wipe db data and recreate"
	@echo "make gradle-build - Run gradle build inside the container"
	@echo "make test         - Run gradle test inside the container"
	@echo "make clean        - Remove containers, network and volumes"
	@echo "make up-host      - Start db in a container and the app on the host (cloud sessions)"
	@echo "make test-host    - Run gradle test on the host (cloud sessions)"

up:
	docker compose up -d

down:
	docker compose down

restart:
	docker compose restart app

build:
	docker compose up -d --build

logs:
	docker compose logs -f app

ps:
	docker compose ps

db-up:
	docker compose up -d db

db-shell:
	docker compose exec db psql -U backend -d backend

db-reset:
	docker compose down
	docker volume rm back-end_postgres-data
	docker compose up -d

gradle-build:
	docker compose run --rm app sh ./gradlew build --no-daemon

test:
	docker compose run --rm app sh ./gradlew test --no-daemon

clean:
	docker compose down -v

# クラウド（Claude アプリの Code タブ）用。app のイメージのビルドは、コンテナの中がクラウドのプロキシの証明書を
# 信頼しないため Gradle のダウンロードで止まる。DB だけコンテナで動かし、アプリはホストの JDK で動かす。
# 接続先は application-local.yml の db:5432（コンテナの名前）ではなく localhost にする。フォアグラウンドで動く
up-host: db-up
	SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/backend ./gradlew bootRun

# クラウド用。テストはホストの JDK で動かす（Testcontainers が Postgres を立てる）。
# ロケールが空だと、日本語のテスト名でテストレポートの生成が失敗するため UTF-8 にする
test-host:
	LANG=C.UTF-8 LC_ALL=C.UTF-8 ./gradlew test
