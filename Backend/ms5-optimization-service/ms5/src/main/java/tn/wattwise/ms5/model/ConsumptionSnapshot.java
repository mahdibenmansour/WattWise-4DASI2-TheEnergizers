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
@Document("consumption_snapshots")
public class ConsumptionSnapshot {
    /** householdId:periodStart, so a corrected value replaces the old one. */
    @Id private String id;
    @Indexed private String householdId;
    private String meterId;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private double consumedKwh;
}
