package tn.wattwise.ms5;

import org.junit.jupiter.api.Test;
import tn.wattwise.ms5.model.Severity;
import tn.wattwise.ms5.service.AnomalyRules;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnomalyRulesTest {

    @Test
    void severityFollowsTheDeviation() {
        assertEquals(Optional.empty(), AnomalyRules.severity(300, 390, 30)); // exactly +30 %
        assertEquals(Optional.of(Severity.LOW), AnomalyRules.severity(300, 412, 30));
        assertEquals(Optional.of(Severity.MEDIUM), AnomalyRules.severity(300, 450, 30));
        assertEquals(Optional.of(Severity.HIGH), AnomalyRules.severity(300, 600, 30));
        assertEquals(Optional.empty(), AnomalyRules.severity(0, 600, 30));
    }
}
