# AGENTS.md

Entry point for AI agents and new developers. See [README.md](README.md) for full details (not duplicated here).

## 1. Overview

A Spring Cloud microservice training system (hotels and reservations) with a React frontend.

Prerequisites (per README):
- JDK >= 25
- Maven >= 3.9.11
- Node 20.19+ or 22.12+
- Docker and docker-compose

## 2. Services

| Directory | Role | Port |
|---|---|---|
| `frontend/` | React, Vite and Cypress UI, served by nginx | 80 |
| `gateway/` | Spring Cloud Gateway | 8080 |
| `config-server/` | Spring Cloud Config (native profile); serves `src/main/resources/config/*.properties` for api, gateway and discovery-server | 8888 |
| `discovery-server/` | Eureka | 8761 |
| `api/` | Spring Boot hotel and reservation REST API, secured as a Keycloak OAuth2 resource server | metrics on 8090 |

Infrastructure: `db` (Postgres 17, in compose), `keycloak/` (port 8180, `realm.json` and the `bookings` theme), `prometheus/` (9090), `grafana/` (3000), `jmeter/`.

## 3. Build, run and test

Whole stack: `docker-compose up` (add `--build` to rebuild images).

Java modules (run inside the module directory). `api`, `gateway` and `discovery-server` have a wrapper (`./mvnw`); `config-server` has none, so use `mvn`.
- Build and test: `./mvnw clean verify`
- Tests only: `./mvnw test`
- `api` integration tests use Testcontainers and need Docker running.

Frontend (`frontend/`), scripts from `package.json`:
- `npm install`
- `npm run dev` (Vite dev server)
- `npm run build` (`tsc -b && vite build`)
- `npm run lint`
- `npm run preview`
- E2E: `npx cypress open --e2e`

## 4. Conventions

- Spring Modulith in `api`: modules are `hotel`, `reservation`, `notifications` and `shared`. Implementation lives in `internal` packages; public events sit at the module root (e.g. `HotelCreatedEvent`, `ReservationCreatedEvent`). Modules talk through events, not internal classes.
- DTOs plus MapStruct mappers; Bean Validation on inputs.
- Errors are RFC 7807 Problem Details, produced by the per-module `*Advice` classes (`HotelAdvice`, `ReservationAdvice`).
- Flyway migrations per module: `api/src/main/resources/db/migration/<module>/V<n>__*.sql`. Never edit an applied migration; add a new one.
- Tests live next to the code under `src/test`, with a `*Fixtures` helper and the naming `*ControllerTest`, `*ServiceTest`, `*RepositoryTest`, `*IntegrationTest`.
- Shared service config lives in `config-server/src/main/resources/config/`.
- Endpoints are under `/api/v1/...`.

## 5. Rules for agents

- Keep changes minimal and focused; do not refactor unrelated code.
- Add or update tests for behaviour changes.
- Never commit secrets. Keycloak and DB credentials in `docker-compose.yml` are dev-only.
- Keep README.md and AGENTS.md consistent.
