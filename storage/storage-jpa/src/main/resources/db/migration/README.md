# Flyway migrations

Drop SQL files here named `V<N>__<snake_case_description>.sql` (e.g. `V1__create_users_table.sql`).

## How it works in this template

| Profile | `ddl-auto` | Flyway | What runs |
|---|---|---|---|
| `local` | `create-drop` | enabled (no-op if empty) | Hibernate creates tables from `@Entity`. Migrations directory can stay empty. |
| `dev` / `stg` / `prod` | `validate` | enabled, **required** | Flyway must create the schema; Hibernate then checks it matches the entities. |

Because of the `validate` mode in shared environments, **deploying with an empty `db/migration/` and any `@Entity` will fail at startup**. That failure is intentional — it forces the team to write the first migration before promoting code beyond local.

## Conventions

- File name: `V<N>__<description>.sql` where `<N>` is a strictly increasing integer. Use `V0001__`, `V0002__`, ... if you want zero-padded sort.
- One change per migration. Easier to roll back, easier to review.
- Never edit a migration after it's been applied to a shared environment. If you need to fix it, write `V<N+1>__fix_<...>.sql`.
- For destructive changes (drop table/column), squash into a deliberate migration and coordinate with the team — Flyway has no automatic rollback.

## When you start a real project on this template

1. Remove the sample `User` domain (controller / service / facade / entity / etc.) **OR** keep it.
2. Write your first migration here as `V1__init.sql` containing your real initial schema.
3. After that, every schema change = a new `V<N+1>__*.sql` file in this directory.

## Repeatable migrations (`R__*.sql`)

Flyway also supports repeatable migrations (views, stored procedures). File name starts with `R__`. They re-run whenever their checksum changes. Not used in this template yet — add if you need them.

## Reference

- Spring Boot Flyway support: https://docs.spring.io/spring-boot/reference/data/sql.html#data.sql.migration.flyway
- Flyway naming: https://documentation.red-gate.com/flyway/flyway-concepts/migrations
