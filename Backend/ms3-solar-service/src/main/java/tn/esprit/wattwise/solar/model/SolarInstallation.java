package tn.esprit.wattwise.solar.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The solar panels on the roof of one household. The household itself belongs to MS1: here we only keep its id. */
@Entity
@Table(name = "solar_installations", indexes = @Index(name = "idx_installation_household", columnList = "householdId"))
@Getter @Setter @NoArgsConstructor
public class SolarInstallation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Id from MS1. A plain number, not a @ManyToOne: MS3 cannot join the tables of another service. */
    @Column(nullable = false)
    private Long householdId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private LocalDate installationDate;

    private Boolean gridConnected = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InstallationStatus status = InstallationStatus.ACTIVE;

    /** Panels have no meaning without their installation: saved and deleted with it. */
    @OneToMany(mappedBy = "installation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SolarPanel> panels = new ArrayList<>();

    public void replacePanels(List<SolarPanel> newPanels) {
        panels.clear();
        newPanels.forEach(panel -> {
            panel.setInstallation(this);
            panels.add(panel);
        });
    }

    public BigDecimal totalCapacityKWp() {
        return panels.stream().map(SolarPanel::capacityKWp).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
