package tn.wattwise.ms5.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("appliance_refs")
public class ApplianceRef {
    @Id private String applianceId;
    @Indexed private String householdId;
    private String category;
    private double powerWatts;
}
