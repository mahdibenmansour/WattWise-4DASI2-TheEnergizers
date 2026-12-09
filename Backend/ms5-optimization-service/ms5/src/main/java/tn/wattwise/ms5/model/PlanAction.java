package tn.wattwise.ms5.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlanAction {
    private String id;
    private String description;
    private LocalDate dueDate;
    private boolean done;
}
