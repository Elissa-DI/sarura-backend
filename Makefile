# One-command runner for the Sarura backend (all services via docker-compose).
# On Windows without `make` installed, use .\run.ps1 instead - same behavior.
#
# Usage:
#   make up       first run: bootstraps .env, then starts everything
#   make build    rebuild images (after changing code) and start
#   make down     stop everything (keeps data)
#   make clean    stop everything AND wipe the postgres volume
#   make logs     tail logs for all services
#   make ps       show which containers are up

.PHONY: up build down clean logs ps env

up: env
	docker compose up -d

build: env
	docker compose up -d --build

down:
	docker compose down

clean:
	docker compose down -v

logs:
	docker compose logs -f

ps:
	docker compose ps

env:
	@if [ ! -f .env ]; then \
		cp .env.example .env; \
		jwt=$$(openssl rand -base64 48 | tr -d '\n' | tr '+/' '-_' | tr -d '='); \
		django=$$(openssl rand -base64 50 | tr -d '\n'); \
		sed -i.bak "s|^JWT_SECRET_KEY=$$|JWT_SECRET_KEY=$$jwt|" .env && rm -f .env.bak; \
		sed -i.bak "s|^DJANGO_SECRET_KEY=$$|DJANGO_SECRET_KEY=$$django|" .env && rm -f .env.bak; \
		echo ""; \
		echo "Created .env with generated JWT_SECRET_KEY and DJANGO_SECRET_KEY."; \
		echo "Still need to fill in manually: AWS_ACCESS_KEY_ID, AWS_SECRET_ACCESS_KEY, PLANT_ID_API_KEY"; \
		echo "Edit .env, then re-run: make up"; \
		echo ""; \
	fi
