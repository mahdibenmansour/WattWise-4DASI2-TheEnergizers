package tn.wattwise.ms5.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("solar_snapshots")
public class SolarSnapshot {
    @Id private String id;
    @Indexed private String householdId;
    private LocalDate recordDate;
    private double producedKwh;
    private double selfConsumedKwh;
}
