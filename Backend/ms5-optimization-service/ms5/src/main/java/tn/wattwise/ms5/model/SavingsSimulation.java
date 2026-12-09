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
@Document("simulations")
public class SavingsSimulation {
    @Id private String id;
    @Indexed private String householdId;
    private String applianceId;
    private String scenario;
    private double currentKwh;
    private double projectedKwh;
    private double estimatedSavingsTnd;
    private ForecastSource forecastSource;
    private Instant createdAt;
}
