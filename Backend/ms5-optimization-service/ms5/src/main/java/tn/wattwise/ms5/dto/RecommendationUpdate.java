package tn.wattwise.ms5.dto;

import jakarta.validation.constraints.*;
import tn.wattwise.ms5.model.RecommendationStatus;

public record RecommendationUpdate(@NotNull RecommendationStatus status) {
}
