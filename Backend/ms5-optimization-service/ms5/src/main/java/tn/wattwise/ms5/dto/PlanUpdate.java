package tn.wattwise.ms5.dto;

import jakarta.validation.constraints.*;
import tn.wattwise.ms5.model.PlanStatus;

public record PlanUpdate(@NotNull PlanStatus status) {
}
