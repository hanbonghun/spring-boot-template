# Agent guide for `spring-boot-template`

> Compact ruleset. For depth see `ARCHITECTURE.md`, `docs/MODULITH.md`, `local-stack/README.md`, `README.md`.

## Project shape

Spring Boot 4.0 service template. Multi-module Gradle (technical isolation) + Spring Modulith (business-domain isolation). Java 21, Hibernate 7, Jackson 3. All observability via OTLP.

Single bootable module: `core/core-api`. Every other module is a library JAR registered via `META-INF/spring/...AutoConfiguration.imports`.

## Invariants (build-enforced — breaking these fails the build)

1. `core-domain` has zero Spring/Jakarta dependencies. Pure Java.
2. Storage / clients / support modules never import from `core-api`.
3. Domain types crossing module boundaries are always from `core-domain`. Never expose a JPA `@Entity` outside `storage-jpa`.
4. `ModulithStructureTest` passes. Run before commit.
5. `./gradlew check` is the gate (compile + tests + spotless + modulith verification).

## Where things live

```
core/core-domain/    pure domain types + value objects + domain exceptions + PORT INTERFACES
core/core-api/       @SpringBootApplication + business modules (Modulith packages)
clients/client-*/    outbound HTTP/queue clients (@HttpExchange, KafkaTemplate, ...)
storage/storage-*/   persistence adapters (JPA, Redis, ...)
support/*/           cross-cutting: observability, security
tests/api-docs/      shared test infrastructure
local-stack/         docker-compose for Grafana/Tempo/Loki/Prometheus/Alertmanager
```

## Recipes

### New business domain (Modulith module)

```
core/core-api/.../com/example/app/<name>/
├── <Name>Facade.java          public interface — the entire public API
├── <Name>Service.java         package-private impl (no `public` on class)
├── <Name>Controller.java      package-private @RestController
├── <Name>NotFoundException.java
├── package-info.java          @ApplicationModule(displayName="<Name>", allowedDependencies = { ... })
├── events/                    public event records, exposed via @NamedInterface("events")
│   └── package-info.java      @NamedInterface("events")
└── internal/                  auto-internal (Modulith hides sub-packages)
```

Other modules talk to this one **only through events**. Direct facade-to-facade calls require an explicit entry in `allowedDependencies`.

### New storage adapter

1. `storage/storage-<tech>/` directory.
2. `build.gradle.kts`: `plugins { id("conventions.spring-library") }` + `api(project(":core:core-domain"))`.
3. Add to `settings.gradle.kts`.
4. `@AutoConfiguration` class + `@ComponentScan("com.example.storage.<tech>")`.
5. Register in `src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.
6. Adapter implements a port from `core-domain`. Never expose persistence types upward.
7. Add `implementation(project(":storage:storage-<tech>"))` in `core-api/build.gradle.kts`.

### New alert / dashboard

- Alert: edit `local-stack/prometheus/alerts.yml`, include the `dashboard` annotation.
- Dashboard: drop JSON in `local-stack/grafana/dashboards/`. Auto-loaded ≤10s.
- Loki log alerts: `local-stack/loki/rules/fake/spring-boot-template.yml`. Auto-polled every 1m.

### New Flyway migration

`storage/storage-jpa/src/main/resources/db/migration/V<N>__<description>.sql`. Strict-incrementing N, one change per file, never edit applied migrations.

## Code style — required

- Constructor injection. No `@Autowired` on fields.
- `record` for DTOs / requests / responses / value objects.
- `final` classes by default. Mark non-final only if extension is intended.
- Package-private classes by default. `public` is a deliberate choice.
- Domain invariants live on the domain object, not in a service procedure.
- Throw a `DomainException` subtype for business errors. `GlobalExceptionHandler` maps them to HTTP status.

## Code style — forbidden

- No Lombok. Records cover it.
- No field injection (`@Autowired` field, `@Value` field).
- No `static` for non-utility methods.
- No business logic in controllers.
- No JPA `@Entity` exposed outside `storage-jpa`.
- No catching `Exception` / `Throwable` (specific types only; global advice goes in `GlobalExceptionHandler`).
- No `Util` / `Helper` / `Manager` class names.
- No `@SpringBootApplication` outside `core-api`.
- No comments that paraphrase code. Comment ONLY when the code can't say it itself (workaround for external bug, invariant compiler can't express, non-obvious *why*).

## Async context propagation

`@Async`, `CompletableFuture`, scheduled tasks, virtual-thread executors all preserve MDC + traceId + spanId + `module` automatically. Wiring lives in `AsyncContextPropagationConfig` (support/observability).

```java
@Async
void sendNotification(UserId id) {
    log.info("sending");   // same traceId/spanId/module as the caller
}
```

Exception: raw `Executors.newFixedThreadPool(...)` is not auto-decorated. Wrap with `ContextPropagatingTaskDecorator` or use the auto-configured `applicationTaskExecutor`.

## Observability — how to instrument

- Custom span on a method: `@io.micrometer.observation.annotation.Observed`. `ObservedAspect` is auto-wired.
- Structured log K/V: `log.atInfo().addKeyValue("userId", id).log("registered")`. Don't string-concat.
- Custom counter/timer: inject `MeterRegistry`. Name pattern: `<domain>.<action>.<outcome>`.
- Cross-module signaling: `ApplicationEventPublisher.publishEvent` — never direct facade calls when an event works.

Never: `System.out.println`, `e.printStackTrace()`. Always logger. Always `throw new XxxException(msg, cause)` (preserve cause).

## Modulith — short version

- Sub-packages under `com.example.app` are modules. Boundaries enforced by `ModulithStructureTest`.
- Events are persisted to `event_publication` table (outbox) automatically. A crashed listener retries on restart.
- `/actuator/modulith` shows runtime module graph + incomplete-publication count.
- Each cross-module call becomes a Tempo span `[<app>] <Module>` and gets a `module` MDC entry (so Loki filters by module work).

Full reference: `docs/MODULITH.md`.

## Testing — what each test type is for

- Unit (`@Tag("unit")`): no Spring context. Lives next to the class. `./gradlew unitTest`.
- Slice (`@WebMvcTest`, `@DataJpaTest`): one slice only. Use sparingly.
- Full context (`@SpringBootTest`): goes through controller → service → adapter → H2. Use for behavior verification.
- `@ApplicationModuleTest` + `PublishedEvents`: Modulith-scoped test. Example: `UserModuleEventTest`.
- `ModulithStructureTest`: don't edit. Fix the violation, not the test.

Rule: if a test needs `@MockBean` on a Spring bean, you probably need a port in `core-domain`, not a mock.

## Decision short-list (prefer left, avoid right)

| | |
|---|---|
| record | class with getters |
| interface (Facade) + package-private impl | public class everywhere |
| constructor injection | field injection |
| composition | inheritance |
| event-driven cross-module | direct facade-to-facade call |
| `core-domain` port + adapter | direct framework call from business code |
| failing test that asserts behavior | mock that asserts a call happened |
| rename method to clarify | comment explaining the method |

## Verify before claiming done

```bash
./gradlew clean check                  # compile + tests + spotless + modulith verification
./gradlew :core:core-api:bootRun       # confirm starts in local profile
./gradlew spotlessApply                # auto-fix format violations
```

CI runs exactly `./gradlew check`. Format violations: `./gradlew spotlessApply`, re-commit.

For new alerts/dashboards: bring up `local-stack`, generate traffic, verify in Grafana. Build passing ≠ feature working.

## Lint / format / hooks

- Spotless + custom import order. Runs as part of `check`. Auto-fix: `./gradlew spotlessApply`.
- Pre-commit hook (`.githooks/pre-commit`) runs `spotlessCheck` only (≤3s). Enable: `git config core.hookspath .githooks`.
- CI: `.github/workflows/ci.yml`. Cancels superseded runs.
- Dependabot: `.github/dependabot.yml`. Weekly grouped PRs.

## Things that look wrong but are intentional

- `core-domain` has no Spring deps. Don't add them — use a port.
- `JpaConfig.@EntityScan` includes `org.springframework.modulith.events.jpa`. Don't remove — Modulith's event publication entity must be scanned.
- `storage-redis` has a Mac-only Netty dependency (`netty-resolver-dns-native-macos`). Silences a startup warning on Mac dev; Linux ignores it.
- buildSrc convention plugins inline BOM coordinates rather than reading from `libs.versions.toml`. Precompiled scripts can't reliably consume the catalog.
- `application-local.yml` falls open on security (no JWT issuer). Setting `spring.security.oauth2.resourceserver.jwt.issuer-uri` flips JWT-protected mode on.

## Where to find things

- Architecture decisions → `ARCHITECTURE.md`
- Modulith deep dive → `docs/MODULITH.md`
- Observability stack ops → `local-stack/README.md`
- Module dependency rules → `README.md` (table)
- Existing alerts / dashboards → `local-stack/prometheus/alerts.yml` + `local-stack/grafana/dashboards/`
