.PHONY: help up down restart build logs ps db-up db-shell db-reset gradle-build test clean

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
