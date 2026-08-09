.PHONY: build up down logs smoke infra-up infra-down infra-logs infra-ps test-java test-python validate validate-kubernetes kubernetes-apply kubernetes-delete generate-benchmark benchmark-queries load-test

build:
	docker compose build

up:
	docker compose up -d --build

down:
	docker compose down

logs:
	docker compose logs -f transaction-service market-data-service analytics-service dashboard

smoke:
	./scripts/smoke-test.sh

infra-up:
	docker compose up -d postgres kafka kafka-ui
	docker compose run --rm kafka-init

infra-down:
	docker compose down

infra-logs:
	docker compose logs -f postgres kafka

infra-ps:
	docker compose ps

test-java:
	cd services/transaction-service && mvn test
	cd services/market-data-service && mvn test

test-python:
	cd services/analytics-service && python -m pytest

validate:
	docker compose config --quiet
	./scripts/validate-kubernetes.sh

validate-kubernetes:
	./scripts/validate-kubernetes.sh

kubernetes-apply:
	kubectl apply -k infrastructure/kubernetes/base

kubernetes-delete:
	kubectl delete -k infrastructure/kubernetes/base

generate-benchmark:
	./scripts/generate-benchmark-data.sh

benchmark-queries:
	./scripts/run-query-benchmark.sh

load-test:
	./scripts/run-load-test.sh
