package tn.wattwise.ms5.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("saving_plans")
public class EnergySavingPlan {
    @Id private String id;
    @Indexed private String householdId;
    private String title;
    private double targetReductionPercent;
    private LocalDate startDate;
    private LocalDate endDate;
    private PlanStatus status;
    /** Composition: actions only exist inside their plan, so they are embedded. */
    @Builder.Default private List<PlanAction> actions = new ArrayList<>();

    public double getProgressPercent() {
        if (actions == null || actions.isEmpty()) return 0;
        return actions.stream().filter(PlanAction::isDone).count() * 100.0 / actions.size();
    }
}
