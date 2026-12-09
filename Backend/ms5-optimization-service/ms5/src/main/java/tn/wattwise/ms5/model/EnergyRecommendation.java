package tn.wattwise.ms5.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("recommendations")
public class EnergyRecommendation {
    @Id private String id;
    @Indexed private String householdId;
    private String applianceId;
    private String anomalyId;
    private RecommendationType type;
    private String title;
    private String description;
    private double estimatedSavingsKwh;
    private Priority priority;
    private RecommendationStatus status;
    private boolean suggestsProfessional;
    private Instant createdAt;
}
