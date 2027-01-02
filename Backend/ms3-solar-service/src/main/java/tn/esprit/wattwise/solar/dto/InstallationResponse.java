package tn.esprit.wattwise.solar.dto;

import tn.esprit.wattwise.solar.model.InstallationStatus;
import tn.esprit.wattwise.solar.model.PanelType;
import tn.esprit.wattwise.solar.model.SolarInstallation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record InstallationResponse(Long id, Long householdId, String name, LocalDate installationDate,
                                   Boolean gridConnected, InstallationStatus status, BigDecimal totalCapacityKWp,
                                   List<Panel> panels) {

    public record Panel(String brand, PanelType panelType, BigDecimal powerRatingW, Integer quantity) {
    }

    public static InstallationResponse from(SolarInstallation i) {
        return new InstallationResponse(i.getId(), i.getHouseholdId(), i.getName(), i.getInstallationDate(),
                i.getGridConnected(), i.getStatus(), i.totalCapacityKWp(),
                i.getPanels().stream()
                        .map(p -> new Panel(p.getBrand(), p.getPanelType(), p.getPowerRatingW(), p.getQuantity()))
                        .toList());
    }
}
