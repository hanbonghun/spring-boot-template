# Spring Boot 4.0 + Modulith Template

> A production-shaped Spring Boot 4.0 starter — modular monolith ready to extract into MSA, observability baked in, agent-driven development rules first-class.

Most Spring Boot templates show you how to write a controller. This one ships the things you actually wire up on day 0 of a new service so you can spend day 1 on the business:

- **Modular monolith that's ready for MSA extraction** — Gradle modules for technical isolation + Spring Modulith for business-domain isolation. Boundaries enforced at compile time *and* test time.
- **Observability that already works** — OTel push to Grafana / Tempo / Loki / Prometheus, 4 dashboards + 10 alert rules pre-provisioned, Alertmanager with Slack/webhook receiver, full async/`@Async` traceId propagation.
- **Agent-driven development rules built in** — `AGENTS.md` + `CLAUDE.md` make AI tools (Claude Code, Cursor, Copilot) follow your project conventions. Rules are enforceable, not advisory.
- **OpenAPI, CI/CD, dependency updates wired** — Springdoc OpenAPI auto-generated, GitHub Actions + Spotless + Dependabot, pre-commit hooks <3s, Flyway migrations placeholder.

Built against Spring Boot **4.0.2** / Spring Modulith **2.0.6** / Java **21** / Gradle **9.0.0**. Every version combination has been verified by running the full stack end-to-end.

## What's different from other Spring Boot templates

| Concern | Most templates | This template |
|---|---|---|
| Module boundaries | Convention / hope | Gradle + Modulith verification, build fails on violation |
| Observability | Actuator + maybe Prometheus | OTLP → LGTM stack, dashboards/alerts provisioned, `@Async` traceId works |
| AI agent integration | None | `AGENTS.md` + `CLAUDE.md` with enforceable rules |
| Spring Boot 4.0 readiness | "We'll get there" | Verified end-to-end, all SB 4.0 breaking changes addressed |
| Database migrations | Not included | Flyway wired, empty `db/migration/` (you write V1) |
| Outbox pattern | Manual | Modulith `event_publication` table auto-managed |

## Quick start

```bash
# Build + test (full pipeline)
./gradlew build

# Run locally with H2 + OTel push to local-stack
./gradlew :core:core-api:bootRun

# Bring up the observability backends (Grafana, Tempo, Loki, Prometheus, Alertmanager)
docker compose -f local-stack/docker-compose.yml up -d
# → http://localhost:3000 (Grafana, anonymous admin)

# Run as a container
docker build -t spring-boot-template:local .
docker run --rm -p 8080:8080 spring-boot-template:local
```

## For agents (Claude / Copilot / Cursor / etc.)

Read [`AGENTS.md`](./AGENTS.md) first. It documents the enforceable rules — module boundaries, port/adapter pattern, what to never do, where to add new things. Compact (~180 lines). Detailed references in [`docs/MODULITH.md`](./docs/MODULITH.md) and [`ARCHITECTURE.md`](./ARCHITECTURE.md).

## Module map

```
spring-boot-template/
├── buildSrc/                       # convention plugins (java-library, spring-library, spring-boot-app)
├── gradle/libs.versions.toml       # version catalog
│
├── core/
│   ├── core-domain/                # pure Java domain model (no Spring)
│   └── core-api/                   # @SpringBootApplication + Modulith app modules
│
├── clients/
│   └── client-http/                # @HttpExchange + RestClient
│
├── storage/
│   ├── storage-jpa/                # Spring Data JPA + Hibernate 7 + QueryDSL
│   └── storage-redis/              # Spring Data Redis (Lettuce)
│
├── support/
│   ├── observability/              # OTel starter + Sentry + Logback OTel appender
│   └── security/                   # Spring Security 6.4 baseline
│
├── tests/
│   └── api-docs/                   # REST Docs + restdocs-api-spec → OpenAPI
│
└── local-stack/                    # docker-compose: OTel Collector + Grafana + Tempo + Loki + Prometheus
```

## Dependency rule (enforced by Gradle)

```
core-api ──► (everything below)
        ├──► core-domain
        ├──► clients/*
        ├──► storage/*
        └──► support/*

storage/*, clients/*, support/* ──► core-domain only
core-domain ──► (nothing)
```

If a storage module tries to import from `com.example.app.*`, the build fails. Ports live in `core-domain` under `com.example.domain.<bc>.port`.

## Runtime profiles

| Profile     | Purpose                          | Config file              |
|-------------|----------------------------------|--------------------------|
| `local`     | Offline dev (H2 + local Redis)   | `application-local.yml`  |
| `dev`       | Shared dev infra                 | `application-dev.yml`    |
| `stg`       | Staging                          | `application-stg.yml`    |
| `prod`      | Production                       | `application-prod.yml`   |

Set with `SPRING_PROFILES_ACTIVE=dev`. Defaults to `local`.

## Bootstrap

Verified working against:

| Component        | Version          |
|------------------|------------------|
| Spring Boot      | 4.0.2            |
| Spring Modulith  | 2.0.6            |
| Spring Framework | 7.0.3            |
| Hibernate ORM    | 7.2.1            |
| Java toolchain   | 21               |
| Gradle           | 9.0.0            |
| Sentry           | 8.26.0 (`sentry-spring-boot-4`) |
| Jackson          | 3.x (`tools.jackson.*`)         |
| Tomcat           | 11.0.15          |

```bash
./gradlew build                         # full build + ModulithStructureTest
./gradlew :core:core-api:bootRun        # local profile, H2 in-memory
```

## Common tasks

```bash
./gradlew test               # all tests
./gradlew unitTest           # @Tag("unit") only — no Spring context, fast CI
./gradlew :core:core-api:test --tests "*ModulithStructureTest*"   # verify module boundaries
./gradlew :tests:api-docs:openapi3   # generate OpenAPI yaml from REST Docs
```

## Adding a new business module

1. Create `core/core-api/src/main/java/com/example/app/<name>/`
2. Add `package-info.java` with `@org.springframework.modulith.ApplicationModule`
3. If it needs persistence, define a `port` interface in `core-domain` and an adapter in `storage-jpa`
4. `ModulithStructureTest` will fail the build if you cross module boundaries directly

## Adding a new tech module

If you need a new storage/integration (e.g. Kafka, S3):
1. Add `storage/storage-kafka/` (or `clients/client-kafka/`) directory
2. Add `include("storage:storage-kafka")` to `settings.gradle.kts`
3. Apply `id("conventions.spring-library")` in the module's `build.gradle.kts`
4. Add as `implementation(project(":storage:storage-kafka"))` in core-api

## Observability quick reference

- **Traces / metrics / logs** → exported via OTLP to `OTEL_EXPORTER_OTLP_ENDPOINT` (default `http://localhost:4318`)
- **Local Grafana/Tempo/Loki/Prometheus/Alertmanager stack** → `docker compose -f local-stack/docker-compose.yml up -d` then http://localhost:3000 (4 dashboards auto-provisioned: API RED, JVM, HikariCP, Logs; 10 alert rules wired to webhook receivers, set `SLACK_WEBHOOK_URL` or `ALERT_WEBHOOK_URL` in `local-stack/.env`)
- **JSON logs** → enabled automatically in `dev/stg/prod` profiles, text logs in `local`
- **Custom spans** → annotate methods with `@io.micrometer.observation.annotation.Observed` (the `ObservedAspect` bean is auto-wired)

### SB 4.0-specific property names

In Spring Boot 4.0 the OTLP **tracing/logging** export properties moved out of `management.otlp.*` into the `management.opentelemetry.*` namespace. Metrics still live under Micrometer:

```yaml
management:
  otlp:
    metrics:
      export:
        url: http://localhost:4318/v1/metrics    # Micrometer-managed
  opentelemetry:
    tracing:
      export:
        otlp:
          endpoint: http://localhost:4318/v1/traces
    logging:
      export:
        otlp:
          endpoint: http://localhost:4318/v1/logs
```

## Endpoints (verified)

```bash
# Health
curl localhost:8080/actuator/health/liveness        # 200 {"status":"UP"}

# Create user
curl -X POST localhost:8080/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"email":"foo@example.com","displayName":"Foo"}'  # 201

# Domain validation → 400
curl -X POST localhost:8080/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"email":"not-an-email","displayName":"X"}'  # 400 USER_INVALID_EMAIL

# Not found → 404
curl localhost:8080/api/v1/users/00000000-0000-0000-0000-000000000000  # 404 USER_NOT_FOUND
```

## What's intentionally NOT included

- **Spring Cloud OpenFeign** — superseded by `@HttpExchange` + `RestClient`
- **Lombok** — Java 21 records cover most VO needs; add yourself if you want it
- **Actuator-exposed `loggers`, `env`, `beans`** — only safe endpoints exposed in prod
- **Kotlin/Coroutines** — pure Java for now; convention plugins are Kotlin DSL only
