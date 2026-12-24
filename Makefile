SHELL := /bin/sh
.PHONY: up down logs ps gates clean
up:
	./scripts/up.sh
down:
	./scripts/down.sh
logs:
	docker compose logs -f --tail=100
ps:
	docker compose ps
gates:
	./scripts/gates.sh
clean:
	docker compose down --volumes --remove-orphans
