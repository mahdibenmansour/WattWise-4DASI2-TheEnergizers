package tn.wattwise.ms5.service;

import tn.wattwise.ms5.model.Severity;

import java.util.Optional;

/** The anomaly business rules, without any database, so they are easy to test. */
public final class AnomalyRules {

    private AnomalyRules() {
    }

    /** Empty when the consumption is normal. */
    public static Optional<Severity> severity(double expectedKwh, double actualKwh, double thresholdPercent) {
        if (expectedKwh <= 0) return Optional.empty();
        double deviation = (actualKwh - expectedKwh) * 100 / expectedKwh;
        if (deviation <= thresholdPercent) return Optional.empty();
        if (deviation < 50) return Optional.of(Severity.LOW);
        if (deviation < 100) return Optional.of(Severity.MEDIUM);
        return Optional.of(Severity.HIGH);
    }
}
