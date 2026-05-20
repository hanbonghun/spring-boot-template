# Spring Modulith — feature reference

Detailed reference for what's wired up vs not, and how to extend. AGENTS.md only has the short version; read this when you actually need to decide whether to adopt a Modulith feature.

## What's active in this template

| Feature | How / where |
|---|---|
| `@ApplicationModule` + verification | Sub-packages under `com.example.app` are modules. `ModulithStructureTest` enforces boundaries via `ApplicationModules.verify()`. |
| Named interfaces (`user::events`) | `com.example.app.user.events/package-info.java` declares `@NamedInterface("events")`. Other modules import the named interface, never the whole module. |
| `ApplicationEventPublisher` + `@ApplicationModuleListener` | `UserService.register()` publishes → `WelcomeEmailListener` listens. |
| **Event Publication Registry (Outbox)** | `modulith-starter-jpa` auto-creates the `event_publication` table. Each `@ApplicationModuleListener` invocation is recorded. **A crashed listener leaves the publication "incomplete" — Modulith retries on restart.** You don't write outbox code yourself. |
| `@ApplicationModuleTest` + `PublishedEvents` | `UserModuleEventTest` is the example. |
| `/actuator/modulith` endpoint | Runtime view of modules, dependencies, named interfaces, **incomplete event publication count**. Curl this in prod to verify the module graph matches expectations. |
| Documentation (PlantUML / AsciiDoc) | `ModulithStructureTest#writesDocumentation()` emits files under `core/core-api/target/spring-modulith-docs/` (component diagram, per-module canvas, AsciiDoc). Commit them if you want them in your repo. |
| **Module-level observability** | `spring-modulith-observability` wraps every cross-module call in a Micrometer Observation. Each call becomes a span `[<app>] <ModuleName>` with attributes `module.key`, `module.method`, `module.invocation-type`. Event publications become `modulith_events_processed_total{module_name, event_type}`. |
| Module-name in MDC | `ModuleNameMdcPropagator` (in `core-api`, next to `Application.java`) listens to Modulith's Observation lifecycle and pushes the current module key into MDC under `module`. Logback's OTel appender exports MDC → Loki sees `module="user"` as a structured-metadata filter. |

## What's NOT active (add when needed)

| Feature | Add when | How |
|---|---|---|
| Event externalization (Kafka/Rabbit/JMS) | You need cross-process delivery, or you're starting MSA extraction | Add `spring-modulith-events-kafka` (or rabbit/jms) + `@Externalized` on the event class |
| `Scenario` API (async event tests) | You adopt `@Async` listeners | Use `Scenario` from `spring-modulith-starter-test` instead of `PublishedEvents` — it has `andWaitForEventOfType(...)` |
| Moments (`HourHasPassed`, etc.) | You have time-based domain logic (cron-driven business events) | Add `spring-modulith-moments` |

**Rule of thumb**: don't add a feature speculatively. Each one increases startup time, cognitive cost, and attack surface.

## Useful queries

### Prometheus (PromQL)

```promql
# 모듈별 이벤트 발행 rate
sum by (module_name, event_type) (rate(modulith_events_processed_total[5m]))

# 모듈별 호출 횟수 (Tempo's span metrics, grouped by module span name)
sum by (span_name) (rate(traces_spanmetrics_calls_total{span_name=~"\\[.*\\].*"}[5m]))

# 특정 모듈의 latency p95
histogram_quantile(0.95,
  sum by (le, span_name) (rate(traces_spanmetrics_latency_bucket{span_name=~"\\[.*\\] User"}[5m])))
```

### Tempo (TraceQL)

```traceql
# notification 모듈을 통과한 trace
{ name =~ "\\[.*\\] Notification.*" }

# 특정 method 호출한 trace
{ .module.method = "register" }
```

### Loki (LogQL)

```logql
# 특정 모듈의 로그만. `module`은 structured metadata로 들어오므로 pipe(`|`) 사용 — stream selector(`{...}`) 아님.
{service_name="spring-boot-template"} | module="user"
{service_name="spring-boot-template"} | module="notification" |= "welcome"
```

## Module dependency declaration

Every module's `package-info.java` declares what it can depend on:

```java
@org.springframework.modulith.ApplicationModule(
        displayName = "Notification",
        allowedDependencies = { "user::events" })
package com.example.app.notification;
```

- `{}` (empty) = no other module dependencies allowed
- `{ "user" }` = the whole `user` module is fair game
- `{ "user::events" }` = only `user`'s `events` Named Interface (the strict, preferred form)

`ModulithStructureTest.verifiesModuleBoundaries()` fails the build if any module imports beyond what's declared here.

## Common mistakes

| Symptom | Likely cause |
|---|---|
| `Could not resolve root entity 'DefaultJpaEventPublication'` at shutdown | `@EntityScan` doesn't include `org.springframework.modulith.events.jpa`. See `JpaConfig`. |
| `ModulithStructureTest` fails after adding a new module | Either the new module needs `package-info.java` with `@ApplicationModule`, or some existing module's import crosses a boundary. |
| `@ApplicationModuleListener` runs but `PublishedEvents.ofType(X)` returns empty in tests | The test isn't `@ApplicationModuleTest`-annotated, or the event is being lost between transactions. |
| OTel logs missing `module` label in Loki | `ModuleNameMdcPropagator` not registered as `@Component`, or auto-config scan path doesn't include its package. |
