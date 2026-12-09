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
@Document("anomalies")
public class ConsumptionAnomaly {
    @Id private String id;
    @Indexed private String householdId;
    private String meterId;
    private Instant detectedAt;
    private double expectedKwh;
    private double actualKwh;
    private Severity severity;
    private AnomalyStatus status;

    public double getDeviationPercent() {
        return expectedKwh == 0 ? 0 : (actualKwh - expectedKwh) * 100 / expectedKwh;
    }
}
