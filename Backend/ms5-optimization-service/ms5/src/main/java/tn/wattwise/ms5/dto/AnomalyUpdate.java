package tn.wattwise.ms5.dto;

import jakarta.validation.constraints.*;
import tn.wattwise.ms5.model.AnomalyStatus;

public record AnomalyUpdate(@NotNull AnomalyStatus status) {
}
