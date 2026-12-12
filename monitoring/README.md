# Monitoring — Prometheus + Grafana

Prometheus collects the metrics of the microservices; Grafana draws them.
Prometheus does **not** use a fixed list of addresses: it asks **Eureka** which instances
are registered and scrapes those that announce metrics in their Eureka metadata.

```
MS6 ──registers (with metadata prometheus-scrape=true)──► Eureka :8761
                                                            ▲
Prometheus :9090 ──"which instances exist?" (every 30 s)────┘
     │
     └──GET http://<MS6 ip>:8086/actuator/prometheus (every 15 s)
     ▲
Grafana :3000 ──PromQL queries──┘
```

## Run

1. Start Docker (on this PC: `C:\Users\MSI\Scripts\Start-Docker.cmd`).
2. Start Eureka and MS6 (IntelliJ or `.\mvnw spring-boot:run`).
3. From this folder:

```powershell
docker compose up -d
```

| Tool | URL | What to show |
|---|---|---|
| Prometheus | http://localhost:9090/targets | `eureka-services` target for ms6-outage-service is **UP** |
| Grafana | http://localhost:3000 (admin / admin) | Dashboards → WattWise → **MS6 Outage Service** |

Stop: `docker compose down`.

## Files

| File | Role |
|---|---|
| `docker-compose.yml` | Prometheus and Grafana containers |
| `prometheus/prometheus.yml` | Eureka service discovery (`eureka_sd_configs`) and relabelling |
| `grafana/provisioning/datasources/prometheus.yml` | Creates the Prometheus datasource automatically |
| `grafana/provisioning/dashboards/dashboards.yml` | Loads the dashboards folder automatically |
| `grafana/dashboards/ms6-outage-service.json` | The MS6 dashboard |

## Adding another service

In the service: add `micrometer-registry-prometheus`, expose `prometheus` in
`management.endpoints.web.exposure.include`, and add to `application.yml`:

```yaml
eureka:
  instance:
    metadata-map:
      prometheus-scrape: "true"
      prometheus-path: /actuator/prometheus
```

Prometheus picks it up on its next Eureka refresh: nothing to change here.

## MS6 dashboard panels

| Panel | PromQL metric |
|---|---|
| MS6 status (found via Eureka) | `up{job="eureka-services"}` |
| Instances registered in Eureka | `prometheus_sd_discovered_targets` |
| Active power cuts | `outage_reports_active` (business gauge) |
| Requests / responses / p95 latency | `http_server_requests_seconds_*` |
| Report changes by action | `outage_reports_changes_total` (business counter) |
| JVM heap | `jvm_memory_used_bytes` |
| RabbitMQ messages | `rabbitmq_published_total`, `rabbitmq_consumed_total` |
