package tn.wattwise.ms5.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.wattwise.ms5.exception.ConflictException;
import tn.wattwise.ms5.exception.NotFoundException;
import tn.wattwise.ms5.model.*;
import tn.wattwise.ms5.repository.*;

import java.util.List;

/** Reading and updating anomalies and recommendations. */
@Service
@RequiredArgsConstructor
public class AdviceService {

    private final AnomalyRepository anomalies;
    private final RecommendationRepository recommendations;
    private final ConsumptionSnapshotRepository snapshots;
    private final ApplianceRefRepository appliances;
    private final SolarSnapshotRepository solar;

    /** A household is known once MS5 received at least one event about it. */
    public void requireKnownHousehold(String householdId) {
        if (!snapshots.existsByHouseholdId(householdId)
                && !appliances.existsByHouseholdId(householdId)
                && !solar.existsByHouseholdId(householdId)) {
            throw new NotFoundException("Household " + householdId + " not found");
        }
    }

    public List<ConsumptionAnomaly> anomalies(String householdId, AnomalyStatus status) {
        requireKnownHousehold(householdId);
        return status == null
                ? anomalies.findByHouseholdIdOrderByDetectedAtDesc(householdId)
                : anomalies.findByHouseholdIdAndStatusOrderByDetectedAtDesc(householdId, status);
    }

    public ConsumptionAnomaly updateAnomaly(String householdId, String id, AnomalyStatus status) {
        ConsumptionAnomaly a = anomalies.findByIdAndHouseholdId(id, householdId)
                .orElseThrow(() -> new NotFoundException("Anomaly " + id + " not found"));
        if (a.getStatus() == AnomalyStatus.RESOLVED && status == AnomalyStatus.OPEN) {
            throw new ConflictException("A resolved anomaly cannot be reopened");
        }
        a.setStatus(status);
        return anomalies.save(a);
    }

    public List<EnergyRecommendation> recommendations(String householdId) {
        requireKnownHousehold(householdId);
        return recommendations.findByHouseholdIdOrderByCreatedAtDesc(householdId);
    }

    public EnergyRecommendation recommendation(String householdId, String id) {
        return recommendations.findByIdAndHouseholdId(id, householdId)
                .orElseThrow(() -> new NotFoundException("Recommendation " + id + " not found"));
    }

    /** NEW -> VIEWED -> ACCEPTED or DISMISSED. The last two are final. */
    public EnergyRecommendation updateRecommendation(String householdId, String id, RecommendationStatus target) {
        EnergyRecommendation r = recommendation(householdId, id);
        RecommendationStatus current = r.getStatus();
        boolean closed = current == RecommendationStatus.ACCEPTED || current == RecommendationStatus.DISMISSED;
        if (current != target && (closed || target == RecommendationStatus.NEW)) {
            throw new ConflictException("Cannot change a recommendation from " + current + " to " + target);
        }
        r.setStatus(target);
        return recommendations.save(r);
    }
}
