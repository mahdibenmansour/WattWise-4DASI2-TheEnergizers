package tn.wattwise.ms5.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.wattwise.ms5.model.*;
import tn.wattwise.ms5.repository.*;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Advice module: detects anomalies and turns them into recommendations. */
@Service
@RequiredArgsConstructor
public class AnalysisService {

    private static final int HISTORY_PERIODS = 3;

    private final ConsumptionSnapshotRepository snapshots;
    private final ApplianceRefRepository appliances;
    private final SolarSnapshotRepository solar;
    private final AnomalyRepository anomalies;
    private final RecommendationRepository recommendations;
    private final NotificationService notifications;

    @Value("${wattwise.anomaly.threshold-percent}")
    private double thresholdPercent;

    /** Expected consumption = average of the previous periods (up to three). */
    public void analyse(ConsumptionSnapshot current) {
        var history = snapshots.findByHouseholdIdOrderByPeriodStartDesc(current.getHouseholdId()).stream()
                .filter(s -> s.getPeriodStart().isBefore(current.getPeriodStart()))
                .limit(HISTORY_PERIODS)
                .toList();
        if (history.isEmpty()) return;

        double expected = history.stream().mapToDouble(ConsumptionSnapshot::getConsumedKwh).average().orElse(0);
        Optional<Severity> severity = AnomalyRules.severity(expected, current.getConsumedKwh(), thresholdPercent);
        if (severity.isEmpty()) return;

        ConsumptionAnomaly anomaly = anomalies.save(ConsumptionAnomaly.builder()
                .householdId(current.getHouseholdId()).meterId(current.getMeterId())
                .detectedAt(Instant.now())
                .expectedKwh(expected).actualKwh(current.getConsumedKwh())
                .severity(severity.get()).status(AnomalyStatus.OPEN)
                .build());
        notifications.notify(anomaly.getHouseholdId(), NotificationType.ANOMALY_ALERT,
                "Unusual consumption",
                String.format(Locale.ROOT, "%.0f kWh used, %.0f kWh expected",
                        anomaly.getActualKwh(), anomaly.getExpectedKwh()),
                "ConsumptionAnomaly", anomaly.getId());
        recommend(anomaly);
    }

    private void recommend(ConsumptionAnomaly anomaly) {
        String householdId = anomaly.getHouseholdId();
        double excess = anomaly.getActualKwh() - anomaly.getExpectedKwh();
        Optional<ApplianceRef> biggest = appliances.findByHouseholdId(householdId).stream()
                .max(Comparator.comparingDouble(ApplianceRef::getPowerWatts));

        var builder = EnergyRecommendation.builder()
                .householdId(householdId).anomalyId(anomaly.getId())
                .estimatedSavingsKwh(Math.round(excess * 0.5))
                .priority(Priority.valueOf(anomaly.getSeverity().name()))
                .status(RecommendationStatus.NEW)
                .createdAt(Instant.now());
        if (biggest.isPresent()) {
            ApplianceRef a = biggest.get();
            builder.type(RecommendationType.APPLIANCE).applianceId(a.getApplianceId())
                    .title("Check your " + a.getCategory())
                    .description("It is your most powerful appliance. Check its settings and maintenance.")
                    .suggestsProfessional(anomaly.getSeverity() == Severity.HIGH);
        } else {
            builder.type(RecommendationType.BEHAVIOR)
                    .title("Reduce standby and peak-time use")
                    .description("Switch off devices on standby and spread heavy use over the day.");
        }
        save(builder.build());
        recommendSolar(householdId);
    }

    /** If much of the solar production is not used at home, suggest shifting use. */
    private void recommendSolar(String householdId) {
        List<SolarSnapshot> records = solar.findByHouseholdIdOrderByRecordDateDesc(householdId);
        if (records.isEmpty()) return;
        SolarSnapshot last = records.get(0);
        if (last.getProducedKwh() <= 0 || last.getSelfConsumedKwh() >= last.getProducedKwh() * 0.6) return;
        save(EnergyRecommendation.builder()
                .householdId(householdId)
                .type(RecommendationType.SOLAR)
                .title("Use more of your solar energy")
                .description("Run heavy appliances during sunny hours.")
                .estimatedSavingsKwh(Math.round(last.getProducedKwh() - last.getSelfConsumedKwh()))
                .priority(Priority.LOW)
                .status(RecommendationStatus.NEW)
                .createdAt(Instant.now())
                .build());
    }

    private void save(EnergyRecommendation recommendation) {
        EnergyRecommendation saved = recommendations.save(recommendation);
        notifications.notify(saved.getHouseholdId(), NotificationType.RECOMMENDATION,
                "New recommendation", saved.getTitle(), "EnergyRecommendation", saved.getId());
    }
}
