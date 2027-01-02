package tn.esprit.wattwise.solar.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import tn.esprit.wattwise.solar.model.PanelType;
import tn.esprit.wattwise.solar.model.SolarPanel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record InstallationRequest(
        @NotNull @Positive Long householdId,
        @NotBlank @Size(max = 100) String name,
        @NotNull @PastOrPresent LocalDate installationDate,
        Boolean gridConnected,
        @NotEmpty List<@Valid @NotNull Panel> panels) {

    public record Panel(
            @NotBlank @Size(max = 60) String brand,
            @NotNull PanelType panelType,
            @NotNull @Positive @Digits(integer = 6, fraction = 2) BigDecimal powerRatingW,
            @NotNull @Positive @Max(1000) Integer quantity) {

        public SolarPanel toEntity() {
            SolarPanel panel = new SolarPanel();
            panel.setBrand(brand);
            panel.setPanelType(panelType);
            panel.setPowerRatingW(powerRatingW);
            panel.setQuantity(quantity);
            return panel;
        }
    }
}
