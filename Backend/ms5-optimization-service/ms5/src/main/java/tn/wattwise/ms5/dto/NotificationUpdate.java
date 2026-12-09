package tn.wattwise.ms5.dto;

import jakarta.validation.constraints.*;

public record NotificationUpdate(@NotNull Boolean read) {
}
