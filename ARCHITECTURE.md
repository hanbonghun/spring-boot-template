# Architecture Decisions

## Why hybrid (multi-module + Modulith)?

Pure multi-module forces a Gradle module per business domain — high friction when domains are small or unstable. Pure Modulith puts everything (JPA, web, business logic) in one module — easy to accidentally couple a domain to Redis.

This template splits **technical** concerns (Gradle modules) from **business** concerns (Modulith packages):

- Gradle modules carry hard, compile-time-enforced boundaries. Storage code *cannot* import application code; the build fails.
- Modulith packages inside `core-api` carry softer boundaries verified by tests. Adding a new domain is a directory, not a settings.gradle edit.

## Hexagonal lite

Ports (interfaces) live in `core-domain` under `com.example.domain.<bc>.port`. Adapters (implementations) live in `storage-jpa`, `clients/client-http`, etc.

`core-domain` has zero Spring or persistence dependencies — it compiles in isolation, which keeps the domain model framework-free and unit-testable in milliseconds.

## Why `core-api` is the single bootable module

A multi-module project where every module is `@SpringBootApplication`-able is a nightmare. One bootable module, one classpath, one set of auto-configurations. All other modules ship as **library JARs** with `@AutoConfiguration` and a `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` file — Spring Boot picks them up automatically.

## Why Sentry-OTel-agentless instead of the Java Agent

The Sentry OTel agent rewrites bytecode at startup and can conflict with Spring Boot 4's own OTel starter. The `agentless` variant lets Sentry consume the spans/logs that `spring-boot-starter-opentelemetry` already produces, with no java agent required and zero startup-time bytecode manipulation.

If you later need wider library coverage (e.g. AWS SDK, OkHttp), prefer adding individual `opentelemetry-instrumentation-*` libraries over re-enabling the agent.

## Why `RepositoriesMode.FAIL_ON_PROJECT_REPOS`

Forces all repository declarations into `settings.gradle.kts`. Prevents per-module repo drift, which is a frequent source of "works locally, fails in CI" issues.

## Virtual threads on by default

`spring.threads.virtual.enabled=true` is set globally. Spring Boot 4 + Java 21 makes virtual threads the default for Tomcat request handling. Watch for two pitfalls:

1. **Synchronized blocks pin carriers** — replace `synchronized` with `ReentrantLock` in hot paths.
2. **Connection pools** — Hikari sized for OS threads (default 10) is now far too small. Either raise `spring.datasource.hikari.maximum-pool-size` to match expected concurrency, or use a semaphore.

## Profiles: 4, not 5

The reference repo uses 5 profiles (local / local-dev / dev / staging / live). `local-dev` (local code, remote dev infra) is rarely worth a dedicated profile — a `local.env` file pointing local config at remote endpoints does the same job with less config drift. Removed.
