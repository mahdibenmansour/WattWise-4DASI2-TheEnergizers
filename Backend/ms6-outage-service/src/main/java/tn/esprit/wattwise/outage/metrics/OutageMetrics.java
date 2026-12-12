package tn.esprit.wattwise.outage.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import tn.esprit.wattwise.outage.model.OutageStatus;
import tn.esprit.wattwise.outage.repository.OutageReportRepository;

/**
 * Business metrics of MS6, published at /actuator/prometheus with the technical ones
 * (HTTP requests, JVM memory...) that Spring Boot already provides.
 *
 *   outage_reports_active                    -> how many power cuts are in progress right now
 *   outage_reports_changes_total{action=...} -> how many reports were CREATED, UPDATED, RESTORED, DELETED
 *
 * Prometheus reads them every 15 s and Grafana draws them.
 */
@Component
public class OutageMetrics {

    private final MeterRegistry registry;

    public OutageMetrics(MeterRegistry registry, OutageReportRepository repository) {
        this.registry = registry;
        // A gauge is read when Prometheus asks: it counts ACTIVE reports in MongoDB at that moment.
        Gauge.builder("outage.reports.active", repository, r -> r.countByStatus(OutageStatus.ACTIVE))
                .description("Power cuts currently in progress")
                .register(registry);
    }

    /** Called by the service after each change. A counter only goes up (it restarts at 0 with the service). */
    public void reportChanged(String action) {
        Counter.builder("outage.reports.changes")
                .description("Outage report changes, by action")
                .tag("action", action)
                .register(registry)   // returns the existing counter if it is already registered
                .increment();
    }
}
