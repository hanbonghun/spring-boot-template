# Claude Code instructions

Read `@AGENTS.md` before touching this repo. Everything in there applies.

## Quick verify loop

```bash
./gradlew clean check                  # full build + tests + module-boundary verification
./gradlew :core:core-api:bootRun       # confirm app boots cleanly in local profile
```

If you change observability config:
```bash
docker compose -f local-stack/docker-compose.yml up -d
# then exercise the app and verify in Grafana at http://localhost:3000
```

## Most common edits — where to start

| If the user asks for... | Start by reading |
|---|---|
| "Add a new domain X" | `core/core-api/src/main/java/com/example/app/user/` (mirror the structure) |
| "Add storage for Y" | `storage/storage-jpa/` (mirror, swap the technology) |
| "Add a new alert" | `local-stack/prometheus/alerts.yml` + `AGENTS.md` § Adding a new alert |
| "Add a new dashboard" | `local-stack/grafana/dashboards/03-database-pool.json` (smallest, easiest to mimic) |
| "Add a new outbound API client" | `clients/client-http/` (mirror — single `@HttpExchange` interface) |
| "Add Spring Security rule" | `support/security/src/main/java/com/example/support/security/SecurityConfig.java` |

## Things that look wrong but are intentional

- `core-domain` has no Spring dependencies. **Don't add them.** Use a port.
- `JpaConfig` has `org.springframework.modulith.events.jpa` in `@EntityScan`. **Don't remove it** — Modulith's event publication entity must be scanned or shutdown breaks.
- `storage-redis` has a Mac-only Netty dependency. **Don't remove it** — silences the macOS DNS resolver warning during local dev.
- Convention plugins (`buildSrc/src/main/kotlin/conventions.*.gradle.kts`) inline BOM coordinates rather than reading from `libs.versions.toml`. This is intentional — `buildSrc` precompiled scripts can't reliably consume the catalog.
- `application-local.yml` falls open on security (no JWT). The conditional in `SecurityConfig` does this when `spring.security.oauth2.resourceserver.jwt.issuer-uri` is absent.

## What NOT to do without asking

- Don't add a new top-level Gradle module unless the user asked. Most additions belong inside an existing module as a new package.
- Don't add Lombok. Records cover 95% of POJO needs.
- Don't add Spring Cloud anything. SB 4.0's `@HttpExchange` replaces Feign; we want to stay native.
- Don't downgrade any major version (Spring Boot, Modulith, Hibernate, Java) — the version matrix is verified.
- Don't suppress the `ModulithStructureTest`. Fix the boundary instead.

## Style reminders (from `@AGENTS.md`)

- No field injection. Constructor only.
- No Lombok.
- Default to package-private. `public` is a deliberate choice.
- Default to no comments. Names should carry the meaning.
- Default to `record` for data, `final class` for behavior.
- No `Util`/`Helper`/`Manager` class names.
