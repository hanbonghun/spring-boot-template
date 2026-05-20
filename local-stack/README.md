# local-stack

Local observability backends wired to OTLP. Spring app emits to a single endpoint; the collector fans out.

```
Spring Boot (host:8080) ──OTLP──▶ otel-collector ─┬─▶ Tempo  (traces)
                                                   ├─▶ Loki   (logs)
                                                   └─▶ Prometheus (metrics)
                                                                       │
                                                                  Grafana
                                                                  (host:3000)
```

## Start / stop

```bash
docker compose -f local-stack/docker-compose.yml up -d
docker compose -f local-stack/docker-compose.yml down            # keep volumes
docker compose -f local-stack/docker-compose.yml down -v         # wipe data
```

## URLs

| Service        | URL                              | Notes                                |
|----------------|----------------------------------|--------------------------------------|
| Grafana        | http://localhost:3000            | Anonymous admin (no login)           |
| Prometheus     | http://localhost:9090            | OTLP receiver on `/api/v1/otlp`, alerts at `/alerts` |
| Tempo          | http://localhost:3200            | Query API                            |
| Loki           | http://localhost:3100            | `/loki/api/v1/rules` for ruler status |
| Alertmanager   | http://localhost:9093            | Active alerts at `/#/alerts`         |
| Collector      | localhost:4317 (gRPC), 4318 (HTTP) | What the app sends to              |

## Sending data from the app

The app's default `application.yml` already points at `http://localhost:4318`. No changes required — just `./gradlew :core:core-api:bootRun` from the project root after the stack is up.

If you want to override:
```bash
OTEL_EXPORTER_OTLP_ENDPOINT=http://localhost:4318 ./gradlew :core:core-api:bootRun
```

## Quick smoke test

```bash
# generate some traffic
for i in {1..10}; do
  curl -s -X POST localhost:8080/api/v1/users \
    -H 'Content-Type: application/json' \
    -d "{\"email\":\"user$i@example.com\",\"displayName\":\"User $i\"}" > /dev/null
done

# in Grafana → Explore → pick Tempo → Search by service.name=spring-boot-template
# in Grafana → Explore → pick Loki → {service_name="spring-boot-template"}
# in Grafana → Explore → pick Prometheus → http_server_requests_seconds_count
```

## Pre-provisioned dashboards

Open Grafana (http://localhost:3000) → Dashboards → 4 entries auto-loaded:

| Dashboard | What it shows | Source |
|---|---|---|
| **01 · API RED** | req/s, error %, p50/p95/p99, per-route breakdown | Tempo span metrics |
| **02 · JVM Health** | heap used vs max, GC pause, threads, CPU | Spring Boot OTLP metrics |
| **03 · Database (HikariCP)** | active/idle/pending, acquire time, timeouts | HikariCP via OTLP |
| **04 · Logs (Loki)** | log rate, error rate by severity, recent error log lines | Loki via OTel logback appender |

Each dashboard has a `$service` / `$job` variable so you can filter to a specific service when more than one is shipping to the stack.

Add new dashboards by dropping a JSON file under `local-stack/grafana/dashboards/` — Grafana picks them up within 10 seconds (no restart needed).

## Datasource correlation

Grafana datasources are pre-provisioned with cross-links:

- **Trace → Logs**: span detail in Tempo has a "Logs for this span" button
- **Logs → Trace**: log line with `trace_id=...` becomes a clickable link to Tempo
- **Trace → Metrics**: Tempo's service map uses Prometheus
- **Metrics → Trace**: Prometheus exemplars link span IDs to Tempo

## Alerts

10 essential SRE alert rules are pre-loaded (9 in Prometheus, 1 in Loki ruler). All route through Alertmanager to webhook receivers.

### Connecting a channel

Copy `.env.example` to `.env` and fill one or both URLs:

```bash
cp local-stack/.env.example local-stack/.env
$EDITOR local-stack/.env
docker compose -f local-stack/docker-compose.yml up -d alertmanager   # picks up env vars
```

| Env var              | Use for |
|----------------------|---------|
| `SLACK_WEBHOOK_URL`  | Slack incoming webhook (`https://hooks.slack.com/services/...`) — alert is pre-formatted with emoji/severity |
| `ALERT_WEBHOOK_URL`  | Generic JSON POST — Discord/Teams/Lark relay, custom HTTP endpoints, anything you control |

Either can be empty. The unset one harmlessly posts to a localhost dead-end.

### Alert catalog

| Group | Alert | Severity | Threshold |
|-------|-------|----------|-----------|
| api          | HighErrorRate         | warning  | 5xx rate > 1% for 5m |
| api          | CriticalErrorRate     | critical | 5xx rate > 5% for 2m |
| api          | HighLatencyP99        | warning  | p99 > 1s for 10m |
| jvm          | HeapNearLimit         | warning  | heap used/max > 85% for 10m |
| jvm          | HeapCritical          | critical | heap used/max > 95% for 3m |
| jvm          | HighProcessCpu        | warning  | process_cpu > 85% for 10m |
| database     | HikariCpPendingHigh   | warning  | pending > 0 for 5m |
| database     | HikariCpExhausted     | critical | active/max ≥ 95% for 2m |
| availability | AppMetricsAbsent      | critical | no metrics for 5m (proxy for "app down") |
| logs (Loki)  | ErrorLogSpike         | warning  | error log rate > 0.5/s for 5m |

Tune thresholds in `prometheus/alerts.yml` and `loki/rules/fake/spring-boot-template.yml`. Prometheus picks up changes on `docker compose restart prometheus`; Loki picks them up automatically (polled every 1m).

### Inhibition

When `AppMetricsAbsent` fires for a service, all other warnings/criticals for that same service are muted — avoids the "the app is down + heap is full" double alert spam.

### Testing a webhook without waiting

Push a synthetic alert directly:

```bash
TS=$(date -u +%Y-%m-%dT%H:%M:%SZ)
curl -X POST http://localhost:9093/api/v2/alerts -H 'Content-Type: application/json' \
  -d "[{
    \"labels\": {\"alertname\":\"Test\",\"severity\":\"warning\",\"service_name\":\"manual\"},
    \"annotations\": {\"summary\":\"webhook smoke test\"},
    \"startsAt\": \"$TS\"
  }]"
```

It routes through Alertmanager exactly like a real alert.

## Useful queries

Run these from Grafana → Explore (pick the appropriate datasource).

### Prometheus

```promql
# RED for the entire app
sum(rate(traces_spanmetrics_calls_total[5m]))                              # throughput
sum(rate(traces_spanmetrics_calls_total{status_code="STATUS_CODE_ERROR"}[5m]))
histogram_quantile(0.99, sum by (le) (rate(traces_spanmetrics_latency_bucket[5m])))

# JVM / DB headline
sum(jvm_memory_used_bytes{job="spring-boot-template",area="heap"})
hikaricp_connections_pending
hikaricp_connections_active / hikaricp_connections_max

# Modulith-specific
sum by (module_name, event_type) (rate(modulith_events_processed_total[5m]))
```

### Tempo (TraceQL)

```traceql
# 모듈별 trace
{ name =~ "\\[.*\\] User.*" }
{ name =~ "\\[.*\\] Notification.*" }

# 특정 비즈니스 메서드 호출
{ .module.method = "register" }

# 에러 trace만
{ status = error }
```

### Loki (LogQL)

```logql
# 전체 로그
{service_name="spring-boot-template"}

# 모듈별 (structured metadata → pipe 사용)
{service_name="spring-boot-template"} | module="user"
{service_name="spring-boot-template"} | module="notification"

# 에러 로그
{service_name="spring-boot-template"} | severity_text="ERROR"

# traceId로 점프 (Tempo 트레이스를 Loki에서 추적)
{service_name="spring-boot-template"} | trace_id="<tempo-에서-복사한-id>"
```

## Notes / known limits

- Storage is on local Docker volumes — wipe with `docker compose down -v`
- Prometheus OTLP receiver requires Prom 2.47+ (`--web.enable-otlp-receiver`). We pin 3.0.1.
- Loki 3.x has a native OTLP receiver on `/otlp` — no Promtail needed.
- The Sentry DSN is independent of this stack. Set `SENTRY_DSN` only when you actually want to ship to Sentry.
